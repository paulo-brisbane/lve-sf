import { loadLanguage } from "/assets/js/ui/i18n.js";

const API = "/api/videos";
const MAX_BYTES = 2 * 1024 * 1024 * 1024; // 2 GB
const STATUS_CLASSES = {
  Uploaded: "bg-sky-100 text-sky-800",
  Processing: "bg-amber-100 text-amber-800",
  Completed: "bg-emerald-100 text-emerald-800"
};

const els = {
  form: document.getElementById("upload-form"),
  file: document.getElementById("video-file"),
  uploadBtn: document.getElementById("upload-btn"),
  progress: document.getElementById("upload-progress"),
  bar: document.getElementById("upload-bar"),
  percent: document.getElementById("upload-percent"),
  uploadMessage: document.getElementById("upload-message"),
  refreshBtn: document.getElementById("refresh-btn"),
  listError: document.getElementById("list-error"),
  empty: document.getElementById("list-empty"),
  table: document.getElementById("video-table"),
  rows: document.getElementById("video-rows")
};

function formatSize(bytes) {
  const units = ["B", "KB", "MB", "GB"];
  let value = bytes;
  let i = 0;
  while (value >= 1024 && i < units.length - 1) {
    value /= 1024;
    i++;
  }
  return value.toFixed(i === 0 ? 0 : 1) + " " + units[i];
}

function showMessage(el, text, ok) {
  el.textContent = text;
  el.classList.remove("hidden", "text-red-600", "text-emerald-700");
  el.classList.add(ok ? "text-emerald-700" : "text-red-600");
}

function hideMessage(el) {
  el.textContent = "";
  el.classList.add("hidden");
}

function setProgress(percent) {
  els.bar.style.width = percent + "%";
  els.percent.textContent = percent + "%";
}

function renderVideos(videos) {
  els.rows.replaceChildren();
  els.empty.classList.toggle("hidden", videos.length > 0);
  els.table.classList.toggle("hidden", videos.length === 0);

  for (const video of videos) {
    const tr = document.createElement("tr");
    tr.className = "border-b border-slate-100 dark:border-slate-700";

    const name = document.createElement("td");
    name.className = "py-2 pr-4 break-all";
    name.textContent = video.fileName;

    const size = document.createElement("td");
    size.className = "py-2 pr-4 whitespace-nowrap";
    size.textContent = formatSize(video.fileSizeBytes);

    const type = document.createElement("td");
    type.className = "py-2 pr-4 whitespace-nowrap";
    type.textContent = video.mimeType;

    const statusCell = document.createElement("td");
    statusCell.className = "py-2";
    const badge = document.createElement("span");
    badge.className = "inline-block rounded-full px-2.5 py-0.5 text-xs font-semibold " +
      (STATUS_CLASSES[video.status] || "bg-slate-100 text-slate-700");
    badge.textContent = video.status;
    statusCell.appendChild(badge);

    tr.append(name, size, type, statusCell);
    els.rows.appendChild(tr);
  }
}

async function loadVideos() {
  hideMessage(els.listError);
  try {
    const response = await fetch(API, { headers: { Accept: "application/json" } });
    if (response.status === 401) {
      window.location.href = "/assets/html/sign-in.html";
      return;
    }
    if (!response.ok) throw new Error("load");
    renderVideos(await response.json());
  } catch {
    showMessage(els.listError, "Could not load your videos. Try again.", false);
  }
}

function uploadFile(file, onProgress) {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("POST", API + "/upload");

    xhr.upload.addEventListener("progress", (event) => {
      if (event.lengthComputable) {
        onProgress(Math.round((event.loaded / event.total) * 100));
      }
    });

    xhr.addEventListener("load", () => {
      if (xhr.status === 201) {
        resolve(JSON.parse(xhr.responseText));
        return;
      }
      if (xhr.status === 401) {
        reject(new Error("Your session has expired. Sign in again."));
        return;
      }
      let message = "";
      try {
        message = JSON.parse(xhr.responseText).error || "";
      } catch {
        // resposta sem corpo JSON
      }
      reject(new Error(message || "Could not upload. Try again."));
    });

    xhr.addEventListener("error", () => {
      reject(new Error("Connection error. Check your network and try again."));
    });

    const body = new FormData();
    body.append("file", file);
    xhr.send(body);
  });
}

els.form.addEventListener("submit", async (event) => {
  event.preventDefault();
  hideMessage(els.uploadMessage);

  const file = els.file.files[0];
  if (!file) {
    showMessage(els.uploadMessage, "Choose a video first.", false);
    return;
  }
  if (!file.type.startsWith("video/")) {
    showMessage(els.uploadMessage, "Choose a video file.", false);
    return;
  }
  if (file.size > MAX_BYTES) {
    showMessage(els.uploadMessage, "The file is larger than 2 GB.", false);
    return;
  }

  els.uploadBtn.disabled = true;
  els.progress.classList.remove("hidden");
  setProgress(0);

  try {
    await uploadFile(file, setProgress);
    showMessage(els.uploadMessage, "Video uploaded.", true);
    els.file.value = "";
    await loadVideos();
  } catch (error) {
    showMessage(els.uploadMessage, error.message, false);
  } finally {
    els.uploadBtn.disabled = false;
    els.progress.classList.add("hidden");
  }
});

els.refreshBtn.addEventListener("click", loadVideos);

loadVideos();

loadLanguage().finally(() => document.body.classList.remove("invisible"));

