const views = {
  setup: document.querySelector("#setup-view"),
  waiting: document.querySelector("#waiting-view"),
  incoming: document.querySelector("#incoming-view"),
  active: document.querySelector("#active-view")
};

const elements = {
  form: document.querySelector("#schedule-form"),
  schedule: document.querySelector("#schedule-button"),
  minutes: document.querySelector("#minutes"),
  contact: document.querySelector("#contact"),
  chips: [...document.querySelectorAll(".time-chip")],
  countdown: document.querySelector("#countdown"),
  scheduledTime: document.querySelector("#scheduled-time"),
  waitingContact: document.querySelector("#waiting-contact"),
  waitingAvatar: document.querySelector("#waiting-avatar"),
  incomingContact: document.querySelector("#incoming-contact"),
  incomingAvatar: document.querySelector("#incoming-avatar"),
  activeContact: document.querySelector("#active-contact"),
  activeAvatar: document.querySelector("#active-avatar"),
  duration: document.querySelector("#call-duration"),
  cancel: document.querySelector("#cancel-button"),
  test: document.querySelector("#test-button"),
  decline: document.querySelector("#decline-button"),
  answer: document.querySelector("#answer-button"),
  hangup: document.querySelector("#hangup-button"),
  install: document.querySelector("#install-button"),
  notifications: document.querySelector("#notifications-button"),
  toast: document.querySelector("#toast")
};

const STORAGE_KEY = "me-llaman-state-v1";
let state = loadState();
let timerId;
let durationId;
let ringId;
let audioContext;
let wakeLock;
let deferredInstallPrompt;
let callStartedAt = 0;

function loadState() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY));
    if (saved?.triggerAt && saved.triggerAt > Date.now()) {
      return saved;
    }
    return { contact: saved?.contact || "Trabajo", triggerAt: 0 };
  } catch {
    return { contact: "Trabajo", triggerAt: 0 };
  }
}

function saveState() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
}

function showView(name) {
  Object.entries(views).forEach(([key, view]) => {
    view.hidden = key !== name;
  });
  document.title = name === "incoming"
    ? `${state.contact} te está llamando`
    : "Me llaman";
}

function initialFor(value) {
  return [...(value || "T").trim()][0]?.toLocaleUpperCase("es") || "T";
}

function populateContact() {
  const contact = state.contact || "Trabajo";
  const initial = initialFor(contact);
  elements.contact.value = contact;
  elements.waitingContact.textContent = contact;
  elements.incomingContact.textContent = contact;
  elements.activeContact.textContent = contact;
  elements.waitingAvatar.textContent = initial;
  elements.incomingAvatar.textContent = initial;
  elements.activeAvatar.textContent = initial;
}

function selectMinutes(value) {
  const minutes = Math.max(1, Math.min(60, Number(value) || 2));
  elements.minutes.value = String(minutes);
  elements.chips.forEach((chip) => {
    const selected = Number(chip.dataset.minutes) === minutes;
    chip.classList.toggle("selected", selected);
    chip.setAttribute("aria-pressed", String(selected));
  });
}

async function prepareAudio() {
  if (!audioContext) {
    const AudioContextClass = window.AudioContext || window.webkitAudioContext;
    if (AudioContextClass) {
      audioContext = new AudioContextClass();
    }
  }
  if (audioContext?.state === "suspended") {
    await audioContext.resume();
  }
}

async function requestWakeLock() {
  if (!("wakeLock" in navigator) || wakeLock) return;
  try {
    wakeLock = await navigator.wakeLock.request("screen");
    wakeLock.addEventListener("release", () => {
      wakeLock = null;
    });
  } catch {
    showToast("No se pudo mantener la pantalla activa. No cierres la PWA.");
  }
}

async function releaseWakeLock() {
  if (!wakeLock) return;
  await wakeLock.release();
  wakeLock = null;
}

function scheduleCall(minutes, contact) {
  state = {
    contact: contact.trim() || "Trabajo",
    triggerAt: Date.now() + minutes * 60_000
  };
  saveState();
  populateContact();
  startWaiting();
}

function startWaiting() {
  stopAllIntervals();
  showView("waiting");
  updateCountdown();
  timerId = window.setInterval(updateCountdown, 250);
  requestWakeLock();
}

function updateCountdown() {
  const remaining = state.triggerAt - Date.now();
  if (remaining <= 0) {
    beginIncomingCall();
    return;
  }

  const totalSeconds = Math.ceil(remaining / 1000);
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  elements.countdown.textContent =
    `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
  elements.scheduledTime.textContent =
    `A las ${new Date(state.triggerAt).toLocaleTimeString("es", {
      hour: "2-digit",
      minute: "2-digit"
    })}`;
}

function playRingPulse() {
  if (!audioContext || audioContext.state !== "running") return;
  const now = audioContext.currentTime;
  [0, 0.18].forEach((offset) => {
    const oscillator = audioContext.createOscillator();
    const gain = audioContext.createGain();
    oscillator.type = "sine";
    oscillator.frequency.setValueAtTime(740, now + offset);
    oscillator.frequency.exponentialRampToValueAtTime(520, now + offset + 0.34);
    gain.gain.setValueAtTime(0.0001, now + offset);
    gain.gain.exponentialRampToValueAtTime(0.24, now + offset + 0.025);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + offset + 0.38);
    oscillator.connect(gain).connect(audioContext.destination);
    oscillator.start(now + offset);
    oscillator.stop(now + offset + 0.4);
  });
}

async function beginIncomingCall() {
  stopAllIntervals();
  state.triggerAt = 0;
  saveState();
  populateContact();
  showView("incoming");
  await requestWakeLock();
  await prepareAudio();
  playRingPulse();
  ringId = window.setInterval(playRingPulse, 1800);
  vibrate([600, 350, 600, 900]);
  showNotification();
}

function stopRinging() {
  window.clearInterval(ringId);
  ringId = undefined;
  vibrate(0);
}

function answerCall() {
  stopRinging();
  callStartedAt = Date.now();
  showView("active");
  updateDuration();
  durationId = window.setInterval(updateDuration, 1000);
}

function updateDuration() {
  const seconds = Math.floor((Date.now() - callStartedAt) / 1000);
  elements.duration.textContent =
    `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}`;
}

function finishCall(message = "") {
  stopAllIntervals();
  stopRinging();
  state.triggerAt = 0;
  saveState();
  releaseWakeLock();
  showView("setup");
  if (message) showToast(message);
}

function stopAllIntervals() {
  window.clearInterval(timerId);
  window.clearInterval(durationId);
  timerId = undefined;
  durationId = undefined;
}

function vibrate(pattern) {
  if ("vibrate" in navigator) {
    navigator.vibrate(pattern);
  }
}

async function showNotification() {
  if (!("Notification" in window) || Notification.permission !== "granted") return;
  const registration = await navigator.serviceWorker?.ready;
  registration?.showNotification(state.contact, {
    body: "Llamada entrante",
    icon: "./icons/icon.svg",
    badge: "./icons/icon.svg",
    tag: "incoming-call",
    renotify: true,
    requireInteraction: true,
    vibrate: [600, 350, 600, 900]
  });
}

async function requestNotifications() {
  if (!("Notification" in window) || Notification.permission !== "default") return;
  try {
    const permission = await Notification.requestPermission();
    elements.notifications.hidden = permission !== "default";
    showToast(permission === "granted"
      ? "Notificaciones activadas"
      : "Puedes seguir usando la llamada sin notificaciones");
  } catch {
    showToast("La llamada visual y sonora seguirá funcionando.");
  }
}

function showToast(message) {
  elements.toast.textContent = message;
  elements.toast.hidden = false;
  window.setTimeout(() => {
    elements.toast.hidden = true;
  }, 3600);
}

elements.chips.forEach((chip) => {
  chip.addEventListener("click", () => selectMinutes(chip.dataset.minutes));
});

elements.minutes.addEventListener("input", () => {
  const value = Number(elements.minutes.value);
  elements.chips.forEach((chip) => {
    const selected = Number(chip.dataset.minutes) === value;
    chip.classList.toggle("selected", selected);
    chip.setAttribute("aria-pressed", String(selected));
  });
});

elements.schedule.addEventListener("click", async () => {
  const minutes = Math.max(1, Math.min(60, Number(elements.minutes.value) || 2));
  scheduleCall(minutes, elements.contact.value);
  await prepareAudio();
});

elements.cancel.addEventListener("click", () => finishCall("Llamada cancelada"));
elements.test.addEventListener("click", beginIncomingCall);
elements.decline.addEventListener("click", () => finishCall("Llamada rechazada"));
elements.answer.addEventListener("click", answerCall);
elements.hangup.addEventListener("click", () => finishCall("Llamada finalizada"));
elements.notifications.addEventListener("click", requestNotifications);

window.addEventListener("beforeinstallprompt", (event) => {
  event.preventDefault();
  deferredInstallPrompt = event;
  elements.install.hidden = false;
});

elements.install.addEventListener("click", async () => {
  if (!deferredInstallPrompt) return;
  deferredInstallPrompt.prompt();
  await deferredInstallPrompt.userChoice;
  deferredInstallPrompt = null;
  elements.install.hidden = true;
});

document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible") {
    if (state.triggerAt > 0) {
      state.triggerAt <= Date.now() ? beginIncomingCall() : requestWakeLock();
    }
    if (audioContext?.state === "suspended") {
      audioContext.resume();
    }
  }
});

if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js");
  });
}

populateContact();
selectMinutes(2);
elements.notifications.hidden =
  !("Notification" in window) || Notification.permission !== "default";
if (state.triggerAt > Date.now()) {
  startWaiting();
} else {
  showView("setup");
}
