const STORAGE_KEY = "codealpha_url_shortener_history";
const MAX_HISTORY = 8;

const shortenForm = document.getElementById("shorten-form");
const urlInput = document.getElementById("url-input");
const submitBtn = document.getElementById("submit-btn");
const errorBox = document.getElementById("error-box");
const resultBox = document.getElementById("result-box");
const resultCode = document.getElementById("result-code");
const resultLink = document.getElementById("result-link");
const resultOriginal = document.getElementById("result-original");
const copyBtn = document.getElementById("copy-btn");

const lookupForm = document.getElementById("lookup-form");
const lookupInput = document.getElementById("lookup-input");
const lookupResult = document.getElementById("lookup-result");

const historySection = document.getElementById("history-section");
const historyList = document.getElementById("history-list");
const clearHistoryBtn = document.getElementById("clear-history-btn");

function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.remove("hidden");
    resultBox.classList.add("hidden");
}

function hideError() {
    errorBox.classList.add("hidden");
    errorBox.textContent = "";
}

function formatErrorPayload(payload, fallbackMessage) {
    if (!payload) {
        return fallbackMessage;
    }
    if (Array.isArray(payload.details) && payload.details.length > 0) {
        return payload.details.join(" | ");
    }
    return payload.message || fallbackMessage;
}

function loadHistory() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        return raw ? JSON.parse(raw) : [];
    } catch {
        return [];
    }
}

function saveHistoryItem(item) {
    const existing = loadHistory().filter((entry) => entry.shortCode !== item.shortCode);
    const updated = [item, ...existing].slice(0, MAX_HISTORY);
    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(updated));
    } catch {
        // Ignore storage quota errors in restricted browsers.
    }
    renderHistory(updated);
}

function renderHistory(items = loadHistory()) {
    historyList.innerHTML = "";
    if (!items.length) {
        historySection.classList.add("hidden");
        return;
    }

    items.forEach((item) => {
        const li = document.createElement("li");
        li.className = "history-item";

        const meta = document.createElement("div");
        meta.className = "history-meta";

        const link = document.createElement("a");
        link.href = item.shortUrl;
        link.target = "_blank";
        link.rel = "noopener noreferrer";
        link.textContent = item.shortUrl;

        const orig = document.createElement("div");
        orig.className = "history-original";
        orig.textContent = item.originalUrl;

        meta.appendChild(link);
        meta.appendChild(orig);

        const copyButton = document.createElement("button");
        copyButton.type = "button";
        copyButton.className = "secondary-btn";
        copyButton.textContent = "Copy";
        copyButton.addEventListener("click", () => copyText(item.shortUrl, copyButton));

        li.appendChild(meta);
        li.appendChild(copyButton);
        historyList.appendChild(li);
    });

    historySection.classList.remove("hidden");
}

async function copyText(text, buttonEl) {
    try {
        await navigator.clipboard.writeText(text);
        const originalText = buttonEl.textContent;
        buttonEl.textContent = "Copied!";
        setTimeout(() => {
            buttonEl.textContent = originalText;
        }, 1500);
    } catch {
        buttonEl.textContent = "Copy failed";
    }
}

shortenForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    hideError();

    const url = urlInput.value.trim();
    submitBtn.disabled = true;
    submitBtn.textContent = "Shortening...";

    try {
        const response = await fetch("/api/urls", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ url })
        });
        const payload = await response.json().catch(() => null);

        if (!response.ok) {
            showError(formatErrorPayload(payload, "Failed to shorten URL."));
            return;
        }

        resultCode.textContent = payload.shortCode;
        resultLink.href = payload.shortUrl;
        resultLink.textContent = payload.shortUrl;
        resultOriginal.textContent = "Target: " + payload.originalUrl;
        resultBox.classList.remove("hidden");

        saveHistoryItem(payload);
        urlInput.value = "";
    } catch {
        showError("Unable to reach the backend server.");
    } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = "Shorten";
    }
});

copyBtn.addEventListener("click", () => {
    if (resultLink.textContent) {
        copyText(resultLink.textContent, copyBtn);
    }
});

lookupForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const code = lookupInput.value.trim();
    if (!code) {
        return;
    }

    lookupResult.classList.remove("hidden");
    lookupResult.textContent = "Looking up...";

    try {
        const response = await fetch(`/api/urls/${encodeURIComponent(code)}`);
        const payload = await response.json().catch(() => null);

        if (!response.ok) {
            lookupResult.textContent = formatErrorPayload(payload, `Short code '${code}' not found.`);
            return;
        }

        lookupResult.innerHTML = "";
        const link = document.createElement("a");
        link.href = payload.shortUrl;
        link.target = "_blank";
        link.rel = "noopener noreferrer";
        link.textContent = payload.shortUrl;
        link.style.color = "var(--accent)";

        const detail = document.createElement("div");
        detail.className = "muted";
        detail.textContent = `Redirects to: ${payload.originalUrl}`;

        lookupResult.appendChild(link);
        lookupResult.appendChild(detail);
    } catch {
        lookupResult.textContent = "Unable to reach the backend server.";
    }
});

clearHistoryBtn.addEventListener("click", () => {
    try {
        localStorage.removeItem(STORAGE_KEY);
    } catch {
        // Ignore storage errors.
    }
    renderHistory([]);
});

renderHistory();
