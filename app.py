import os
from html import escape

from dotenv import load_dotenv
from flask import Flask, jsonify, render_template, request
from openai import OpenAI

load_dotenv("app.env")

app = Flask(__name__)

MAX_MESSAGE_LENGTH = 300
MODEL_NAME = "gpt-4.1-mini"
SYSTEM_PROMPT = (
    "You are Dr. Budget, a helpful student finance assistant. "
    "Give simple, practical budgeting advice in a friendly tone."
)

OPENAI_API_KEY = os.getenv("OPENAI_API_KEY", "").strip()
client = OpenAI(api_key=OPENAI_API_KEY) if OPENAI_API_KEY else None


@app.route("/", methods=["GET"])
def index():
    return render_template("index.html")


@app.route("/chat", methods=["POST"])
def chat():
    try:
        data = request.get_json(silent=True) or {}
        raw_message = data.get("message", "")

        if not isinstance(raw_message, str):
            return jsonify({"reply": "Please send a valid text message."}), 400

        user_message = raw_message.strip()
        if not user_message:
            return jsonify({"reply": "Please type a message before sending."}), 400

        if len(user_message) > MAX_MESSAGE_LENGTH:
            return jsonify({"reply": "Message is too long."}), 400

        if client is None:
            return jsonify({"reply": "Missing OPENAI_API_KEY in app.env."}), 500

        safe_user_message = escape(user_message)
        response = client.responses.create(
            model=MODEL_NAME,
            input=[
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": safe_user_message},
            ],
            temperature=0.6,
            max_output_tokens=300,
        )

        bot_reply = (response.output_text or "").strip()
        if not bot_reply:
            bot_reply = "I could not generate a response. Please try again."

        return jsonify({"reply": escape(bot_reply)})
    except Exception:
        return jsonify({"reply": "Server error. Please try again."}), 500


if __name__ == "__main__":
    app.run(debug=True)
