const tabs = document.querySelectorAll(".tab");
const panels = document.querySelectorAll(".panel");
const messages = document.querySelector("#messages");
const chatForm = document.querySelector("#chatForm");
const messageInput = document.querySelector("#messageInput");
const conversationInput = document.querySelector("#conversationId");
const textIngestForm = document.querySelector("#textIngestForm");
const fileIngestForm = document.querySelector("#fileIngestForm");
const documentStatus = document.querySelector("#documentStatus");
const evaluationForm = document.querySelector("#evaluationForm");
const newConversationButton = document.querySelector("#newConversationButton");
const conversationStorageKey = "rag.conversationId";

function createConversationId() {
    return crypto.randomUUID();
}

function saveConversationId(conversationId) {
    conversationInput.value = conversationId;
    try {
        sessionStorage.setItem(conversationStorageKey, conversationId);
    }
    catch (error) {
        // The in-memory ID still works if browser storage is unavailable.
    }
}

let conversationId;
try {
    conversationId = sessionStorage.getItem(conversationStorageKey);
}
catch (error) {
    conversationId = null;
}
saveConversationId(conversationId || createConversationId());

newConversationButton.addEventListener("click", () => {
    saveConversationId(createConversationId());
    messages.replaceChildren();
    messageInput.focus();
});

tabs.forEach((tab) => {
    tab.addEventListener("click", () => {
        tabs.forEach((item) => item.classList.remove("active"));
        panels.forEach((panel) => panel.classList.remove("active"));
        tab.classList.add("active");
        document.querySelector(`#${tab.dataset.tab}`).classList.add("active");
    });
});

chatForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const mode = event.submitter.dataset.mode;
    const message = messageInput.value.trim();
    if (!message) {
        return;
    }

    addMessage("user", message);
    messageInput.value = "";

    if (mode === "stream") {
        await sendStreamingChat(message);
    }
    else {
        await sendStandardChat(message);
    }
});

textIngestForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const payload = {
        source: document.querySelector("#textSource").value.trim(),
        content: document.querySelector("#textContent").value
    };

    const response = await fetch("/api/documents/text", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    });
    documentStatus.textContent = JSON.stringify(await response.json(), null, 2);
});

fileIngestForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const files = document.querySelector("#fileInput").files;
    const formData = new FormData();
    Array.from(files).forEach((file) => formData.append("files", file));

    const response = await fetch("/api/documents/files", {
        method: "POST",
        body: formData
    });
    documentStatus.textContent = JSON.stringify(await response.json(), null, 2);
});

evaluationForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const cases = JSON.parse(document.querySelector("#evaluationCases").value);
    const response = await fetch("/api/evaluations", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ cases })
    });
    renderEvaluation(await response.json());
});

async function sendStandardChat(message) {
    const response = await fetch("/api/chat", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(chatPayload(message))
    });
    const data = await response.json();
    saveConversationId(data.conversationId);
    addMessage("assistant", data.answer, data.citations);
}

async function sendStreamingChat(message) {
    const messageElement = addMessage("assistant", "");
    const contentElement = messageElement.querySelector(".content");
    const citationsElement = messageElement.querySelector(".citations");

    const response = await fetch("/api/chat/stream", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(chatPayload(message))
    });

    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";

    while (true) {
        const { value, done } = await reader.read();
        if (done) {
            break;
        }

        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split("\n\n");
        buffer = events.pop();
        events.forEach((rawEvent) => handleStreamEvent(rawEvent, contentElement, citationsElement));
    }
}

function handleStreamEvent(rawEvent, contentElement, citationsElement) {
    rawEvent.split("\n")
        .filter((line) => line.startsWith("data:"))
        .map((line) => line.slice(5).trim())
        .filter(Boolean)
        .forEach((dataLine) => {
            const event = JSON.parse(dataLine);
            if (event.type === "metadata") {
                saveConversationId(event.conversationId);
                citationsElement.innerHTML = renderCitations(event.citations);
            }
            if (event.type === "token") {
                contentElement.textContent += event.content;
            }
        });
}

function chatPayload(message) {
    return {
        message,
        conversationId: conversationInput.value.trim() || undefined,
        provider: "ollama"
    };
}

function addMessage(role, content, citations = []) {
    const element = document.createElement("article");
    element.className = `message ${role}`;
    element.innerHTML = `
        <div class="role">${role}</div>
        <div class="content">${escapeHtml(content)}</div>
        <div class="citations">${renderCitations(citations)}</div>
    `;
    messages.appendChild(element);
    messages.scrollTop = messages.scrollHeight;
    return element;
}

function renderCitations(citations = []) {
    if (!citations.length) {
        return "";
    }

    return citations.map((citation) => `
        <div class="citation">
            <strong>${escapeHtml(citation.source)}</strong>
            <div>${escapeHtml(citation.snippet)}</div>
        </div>
    `).join("");
}

function renderEvaluation(data) {
    document.querySelector("#totalCases").textContent = data.totalCases;
    document.querySelector("#groundedRate").textContent = `${Math.round(data.groundedRate * 100)}%`;
    document.querySelector("#coverage").textContent = `${Math.round(data.averageExpectedTermCoverage * 100)}%`;
    document.querySelector("#latency").textContent = `${data.averageLatencyMillis} ms`;

    document.querySelector("#evaluationResults").innerHTML = data.results.map((result) => `
        <article class="result">
            <strong>${escapeHtml(result.question)}</strong>
            <p>${escapeHtml(result.actualAnswer)}</p>
            <small>${result.citationCount} citations | ${Math.round(result.expectedTermCoverage * 100)}% expected-term coverage | ${result.latencyMillis} ms</small>
        </article>
    `).join("");
}

function escapeHtml(value = "") {
    return value.replace(/[&<>"']/g, (char) => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[char]));
}
