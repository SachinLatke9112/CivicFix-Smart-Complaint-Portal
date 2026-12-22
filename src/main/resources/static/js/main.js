// CivicFix Interactive UI Enhancements (Pure Vanilla JavaScript)

document.addEventListener("DOMContentLoaded", () => {
    initMobileNav();
    initActiveNavLinks();
    initDismissibleAlerts();
    initPhotoUploadDropzone();
    initDescriptionCounter();
    initConfirmForms();
    initPasswordToggles();
    initCopyTrackingCodes();
    initStatCountUp();
});

// 1. Mobile navigation toggle
function initMobileNav() {
    const toggle = document.getElementById("navToggle");
    const links = document.getElementById("navLinks");
    if (!toggle || !links) return;

    toggle.addEventListener("click", () => {
        const isOpen = links.classList.toggle("open");
        toggle.setAttribute("aria-expanded", String(isOpen));
    });
}

// 2. Highlight the active navigation link based on current URL
function initActiveNavLinks() {
    const path = window.location.pathname;
    document.querySelectorAll(".nav-link").forEach((link) => {
        const href = link.getAttribute("href");
        if (!href || href.startsWith("#")) return;
        const linkPath = href.split("?")[0].split("#")[0];
        if (linkPath === "/") {
            if (path === "/") link.classList.add("active");
        } else if (path === linkPath || path.startsWith(linkPath + "/")) {
            link.classList.add("active");
        }
    });
}

// 3. Dismissible flash alerts
function initDismissibleAlerts() {
    document.querySelectorAll(".alert").forEach((alertBox) => {
        if (alertBox.querySelector(".alert-close") || alertBox.dataset.static === "true") return;
        const closeBtn = document.createElement("button");
        closeBtn.type = "button";
        closeBtn.className = "alert-close";
        closeBtn.setAttribute("aria-label", "Dismiss message");
        closeBtn.innerHTML = "&times;";
        closeBtn.addEventListener("click", () => alertBox.remove());
        alertBox.appendChild(closeBtn);
    });
}

// 4. Drag-and-drop photo upload zone with live preview & clear button
function initPhotoUploadDropzone() {
    const photoInput = document.getElementById("photo");
    const dropzone = document.getElementById("uploadDropzone");
    const previewWrapper = document.getElementById("photoPreviewWrapper");
    const previewImage = document.getElementById("photoPreview");
    const previewName = document.getElementById("photoPreviewName");
    const clearBtn = document.getElementById("clearPhotoBtn");

    if (!photoInput || !previewWrapper || !previewImage) return;

    const resetPreview = () => {
        photoInput.value = "";
        previewWrapper.hidden = true;
        previewImage.removeAttribute("src");
        if (previewName) previewName.textContent = "";
    };

    const showFile = (file) => {
        if (!file) {
            resetPreview();
            return;
        }
        const maxBytes = 5 * 1024 * 1024;
        if (file.size > maxBytes) {
            alert("Selected image is larger than 5 MB. Please choose a smaller file.");
            resetPreview();
            return;
        }
        const reader = new FileReader();
        reader.onload = (event) => {
            previewImage.src = event.target.result;
            if (previewName) {
                const kb = Math.round(file.size / 1024);
                previewName.textContent = `${file.name} (${kb} KB)`;
            }
            previewWrapper.hidden = false;
        };
        reader.readAsDataURL(file);
    };

    photoInput.addEventListener("change", () => {
        const file = photoInput.files && photoInput.files[0];
        showFile(file);
    });

    if (clearBtn) {
        clearBtn.addEventListener("click", resetPreview);
    }

    if (dropzone) {
        ["dragenter", "dragover"].forEach((evtName) => {
            dropzone.addEventListener(evtName, (e) => {
                e.preventDefault();
                dropzone.classList.add("is-dragover");
            });
        });
        ["dragleave", "drop"].forEach((evtName) => {
            dropzone.addEventListener(evtName, (e) => {
                e.preventDefault();
                dropzone.classList.remove("is-dragover");
            });
        });
    }
}

// 5. Live character counter on complaint description
function initDescriptionCounter() {
    const desc = document.getElementById("description");
    const counter = document.getElementById("descCounter");
    if (!desc || !counter) return;

    const update = () => {
        counter.textContent = `${desc.value.length} / 2000`;
    };
    desc.addEventListener("input", update);
    update();
}

// 6. Confirmation dialogs for sensitive actions
function initConfirmForms() {
    document.querySelectorAll("form[data-confirm]").forEach((form) => {
        form.addEventListener("submit", (event) => {
            const message = form.getAttribute("data-confirm");
            if (message && !window.confirm(message)) {
                event.preventDefault();
            }
        });
    });
}

// 7. Show/Hide password toggle buttons
function initPasswordToggles() {
    document.querySelectorAll("[data-toggle-password]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const targetId = btn.getAttribute("data-toggle-password");
            const input = document.getElementById(targetId);
            if (!input) return;
            const show = input.type === "password";
            input.type = show ? "text" : "password";
            btn.textContent = show ? "Hide" : "Show";
        });
    });
}

// 8. Click-to-copy tracking codes on detail pages
function initCopyTrackingCodes() {
    document.querySelectorAll(".copy-code").forEach((el) => {
        el.setAttribute("title", "Click to copy tracking ID");
        el.addEventListener("click", async () => {
            const original = el.textContent.trim();
            try {
                await navigator.clipboard.writeText(original);
                el.textContent = "Copied!";
                setTimeout(() => {
                    el.textContent = original;
                }, 1300);
            } catch {
                // Clipboard API unavailable; ignore gracefully
            }
        });
    });
}

// 9. Smooth count-up animation for KPI dashboard numbers
function initStatCountUp() {
    const prefersReduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (prefersReduced) return;

    document.querySelectorAll(".stat-value").forEach((el) => {
        const raw = el.textContent.trim();
        const match = raw.match(/^(\d+(?:\.\d+)?)(%?)$/);
        if (!match) return;

        const target = parseFloat(match[1]);
        const suffix = match[2];
        if (target === 0 || Number.isNaN(target)) return;

        const isFloat = match[1].includes(".");
        const duration = 550;
        const start = performance.now();

        const tick = (now) => {
            const progress = Math.min((now - start) / duration, 1);
            const eased = 1 - Math.pow(1 - progress, 3);
            const value = target * eased;
            el.textContent = (isFloat ? value.toFixed(1) : Math.round(value)) + suffix;
            if (progress < 1) {
                requestAnimationFrame(tick);
            } else {
                el.textContent = raw;
            }
        };
        requestAnimationFrame(tick);
    });
}
