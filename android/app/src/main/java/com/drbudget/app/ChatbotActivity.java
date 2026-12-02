package com.drbudget.app;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ChatbotActivity extends AppCompatActivity {

    private RecyclerView recyclerChat;
    private EditText editMessage;
    private ChatAdapter chatAdapter;
    private List<ChatMessage> chatMessages;
    private OpenAiApiHelper openAiApiHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);

        setTitle("Dr. Budget Chatbot");

        recyclerChat = findViewById(R.id.recyclerChat);
        editMessage = findViewById(R.id.editChatMessage);
        Button buttonSend = findViewById(R.id.buttonSend);

        openAiApiHelper = new OpenAiApiHelper();

        chatMessages = new ArrayList<>();
        chatAdapter = new ChatAdapter(chatMessages);

        recyclerChat.setLayoutManager(new LinearLayoutManager(this));
        recyclerChat.setAdapter(chatAdapter);

        addBotMessage("Hi! I am Dr. Budget. Ask me about your spending and budgeting.");

        buttonSend.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {
        String userText = editMessage.getText().toString().trim();
        if (TextUtils.isEmpty(userText)) {
            return;
        }

        addUserMessage(userText);
        editMessage.setText("");

        if (!openAiApiHelper.isConfigured()) {
            addBotMessage("Please set your OpenAI API key in OpenAiApiHelper.java");
            return;
        }

        addBotMessage("Thinking...");
        int thinkingIndex = chatMessages.size() - 1;

        openAiApiHelper.sendMessage(userText, new OpenAiApiHelper.ChatCallback() {
            @Override
            public void onSuccess(String reply) {
                runOnUiThread(() -> {
                    chatMessages.set(thinkingIndex, new ChatMessage(reply, false));
                    chatAdapter.notifyItemChanged(thinkingIndex);
                    recyclerChat.scrollToPosition(chatMessages.size() - 1);
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> {
                    chatMessages.set(thinkingIndex, new ChatMessage(errorMessage, false));
                    chatAdapter.notifyItemChanged(thinkingIndex);
                    recyclerChat.scrollToPosition(chatMessages.size() - 1);
                });
            }
        });
    }

    private void addUserMessage(String text) {
        chatMessages.add(new ChatMessage(text, true));
        chatAdapter.notifyItemInserted(chatMessages.size() - 1);
        recyclerChat.scrollToPosition(chatMessages.size() - 1);
    }

    private void addBotMessage(String text) {
        chatMessages.add(new ChatMessage(text, false));
        chatAdapter.notifyItemInserted(chatMessages.size() - 1);
        recyclerChat.scrollToPosition(chatMessages.size() - 1);
    }
}
