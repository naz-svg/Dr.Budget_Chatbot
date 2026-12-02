const chatForm = document.getElementById("chatForm");
const messageInput = document.getElementById("messageInput");
const chatArea = document.getElementById("chatArea");
const typingIndicator = document.getElementById("typingIndicator");
const errorArea = document.getElementById("errorArea");
const sendButton = document.getElementById("sendButton");
const financePieCanvas = document.getElementById("financePieChart");

const MAX_LENGTH = 300;
const totals = {
    gained: 0,
    spent: 0,
    saved: 0
};

const financeChart = new Chart(financePieCanvas, {
    type: "pie",
    data: {
        labels: ["Spent", "Saved", "Remaining Income"],
        datasets: [
            {
                data: [1, 1, 1],
                backgroundColor: ["#ef4444", "#10b981", "#3b82f6"],
                borderColor: "#ffffff",
                borderWidth: 2
            }
        ]
    },
    options: {
        responsive: true,
        plugins: {
            legend: {
                position: "bottom"
            }
        }
    }
});

function addBubble(role, text) {
    const bubble = document.createElement("div");
    bubble.classList.add("bubble", role);
    // textContent keeps rendering safe and avoids script injection.
    bubble.textContent = text;
    chatArea.appendChild(bubble);
    chatArea.scrollTop = chatArea.scrollHeight;
}

function showError(message) {
    errorArea.textContent = message;
    errorArea.classList.remove("hidden");
}

function clearError() {
    errorArea.textContent = "";
    errorArea.classList.add("hidden");
}

function setLoading(isLoading) {
    sendButton.disabled = isLoading;
    messageInput.disabled = isLoading;
    typingIndicator.classList.toggle("hidden", !isLoading);
}

function sumRMValues(message) {
    const regex = /(?:rm|RM)\s*([0-9]+(?:\.[0-9]+)?)/g;
    let match;
    let total = 0;

    while ((match = regex.exec(message)) !== null) {
        total += Number(match[1]);
    }

    return total;
}

function parseFinancialData(message) {
    const lower = message.toLowerCase();

    const patterns = {
        gained: /(gain|gained|earn|earned|income|salary)[^\d]*rm\s*([0-9]+(?:\.[0-9]+)?)/gi,
        spent: /(spend|spent|buy|bought|pay|paid|expense)[^\d]*rm\s*([0-9]+(?:\.[0-9]+)?)/gi,
        saved: /(save|saved|saving)[^\d]*rm\s*([0-9]+(?:\.[0-9]+)?)/gi
    };

    const result = { gained: 0, spent: 0, saved: 0 };

    for (const key in patterns) {
        let match;
        while ((match = patterns[key].exec(lower)) !== null) {
            result[key] += Number(match[2]);
        }
    }

    return result;
}

function updateFinanceTotalsFromMessage(message) {
    const data = parseFinancialData(message);

    totals.gained += data.gained;
    totals.spent += data.spent;
    totals.saved += data.saved;

    // auto-calculate savings if not provided
    if (data.saved === 0 && data.gained > 0 && data.spent > 0) {
        const inferredSave = Math.max(data.gained - data.spent, 0);
        totals.saved += inferredSave;
    }

    updateFinanceChart();
}

function updateFinanceChart() {
    const remainingIncome = Math.max(totals.gained - totals.spent - totals.saved, 0);
    const hasData = totals.spent > 0 || totals.saved > 0 || remainingIncome > 0;

    financeChart.data.datasets[0].data = hasData
        ? [totals.spent, totals.saved, remainingIncome]
        : [1, 1, 1];
    financeChart.update();
}

chatForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearError();

    const message = messageInput.value.trim();

    if (!message) {
        showError("Please enter a message.");
        return;
    }

    if (message.length > MAX_LENGTH) {
        showError(`Message must be ${MAX_LENGTH} characters or fewer.`);
        return;
    }

    addBubble("user", message);
    updateFinanceTotalsFromMessage(message);
    messageInput.value = "";
    setLoading(true);

    try {
        const response = await fetch("/chat", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ message })
        });

        let data = null;
        try {
            data = await response.json();
        } catch (error) {
            showError("Received an invalid response from the server.");
            return;
        }

        const reply = typeof data.reply === "string" ? data.reply : "";
        if (!response.ok) {
            showError(reply || "Could not process your request. Please try again.");
            return;
        }

        if (!reply) {
            showError("No reply received. Please try again.");
            return;
        }

        addBubble("bot", reply);
    } catch (error) {
        showError("Network issue detected. Please check your connection and try again.");
    } finally {
        setLoading(false);
        messageInput.focus();
    }
});
