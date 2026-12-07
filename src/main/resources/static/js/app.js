/**
 * Digital Lost & Found Portal - Core Interactive 3D & UX Controller
 */
document.addEventListener('DOMContentLoaded', () => {
    // 1. Dismiss page loader quickly
    const loader = document.getElementById('pageLoader');
    if (loader) {
        setTimeout(() => loader.classList.add('hidden'), 180);
    }

    // 2. Interactive 3D Card Tilt on desktop pointers
    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (!prefersReducedMotion && window.innerWidth >= 768) {
        document.querySelectorAll('.tilt-3d').forEach((card) => {
            card.addEventListener('mousemove', (e) => {
                const rect = card.getBoundingClientRect();
                const x = e.clientX - rect.left;
                const y = e.clientY - rect.top;
                const rotateY = ((x / rect.width) - 0.5) * 8;
                const rotateX = ((0.5 - (y / rect.height))) * 8;
                card.style.transform = `perspective(1000px) rotateX(${rotateX.toFixed(2)}deg) rotateY(${rotateY.toFixed(2)}deg) translateY(-4px)`;
            });
            card.addEventListener('mouseleave', () => {
                card.style.transform = 'perspective(1000px) rotateX(0deg) rotateY(0deg) translateY(0px)';
            });
        });
    }

    // 3. GSAP Animations & Scroll Reveals
    if (typeof gsap !== 'undefined' && !prefersReducedMotion) {
        if (typeof ScrollTrigger !== 'undefined') {
            gsap.registerPlugin(ScrollTrigger);
        }

        gsap.from('.gsap-hero', {
            y: 26,
            opacity: 0,
            duration: 0.75,
            stagger: 0.1,
            ease: 'power3.out',
            clearProps: 'transform,opacity'
        });

        document.querySelectorAll('.gsap-reveal').forEach((el) => {
            gsap.from(el, {
                scrollTrigger: {
                    trigger: el,
                    start: 'top 88%',
                    once: true
                },
                y: 24,
                opacity: 0,
                duration: 0.65,
                ease: 'power2.out',
                clearProps: 'transform,opacity'
            });
        });
    }

    // 4. Animated Statistics Counters
    document.querySelectorAll('[data-counter]').forEach((el) => {
        const target = parseInt(el.getAttribute('data-counter') || '0', 10);
        if (isNaN(target) || target === 0) {
            el.textContent = '0';
            return;
        }
        let current = 0;
        const duration = 900;
        const stepTime = 20;
        const steps = duration / stepTime;
        const increment = target / steps;

        const timer = setInterval(() => {
            current += increment;
            if (current >= target) {
                el.textContent = target.toLocaleString();
                clearInterval(timer);
            } else {
                el.textContent = Math.floor(current).toLocaleString();
            }
        }, stepTime);
    });

    // 5. Image Upload Dropzone & Live Preview
    const dropzone = document.getElementById('imageDropzone');
    const fileInput = document.getElementById('imageFileInput');
    const previewImg = document.getElementById('imagePreview');
    const previewWrap = document.getElementById('imagePreviewWrap');
    const fileNameLabel = document.getElementById('selectedFileName');

    if (dropzone && fileInput) {
        dropzone.addEventListener('click', () => fileInput.click());

        dropzone.addEventListener('dragover', (e) => {
            e.preventDefault();
            dropzone.classList.add('dragover');
        });

        dropzone.addEventListener('dragleave', () => {
            dropzone.classList.remove('dragover');
        });

        dropzone.addEventListener('drop', (e) => {
            e.preventDefault();
            dropzone.classList.remove('dragover');
            if (e.dataTransfer.files && e.dataTransfer.files.length > 0) {
                fileInput.files = e.dataTransfer.files;
                handleFilePreview(e.dataTransfer.files[0]);
            }
        });

        fileInput.addEventListener('change', () => {
            if (fileInput.files && fileInput.files[0]) {
                handleFilePreview(fileInput.files[0]);
            }
        });
    }

    function handleFilePreview(file) {
        if (!file.type.startsWith('image/')) {
            alert('Please select a valid image file (JPG, PNG, WEBP, GIF).');
            fileInput.value = '';
            return;
        }
        if (file.size > 5 * 1024 * 1024) {
            alert('Image size must be under 5 MB.');
            fileInput.value = '';
            return;
        }
        if (fileNameLabel) {
            fileNameLabel.textContent = file.name + ' (' + Math.round(file.size / 1024) + ' KB)';
        }
        if (previewImg && previewWrap) {
            const reader = new FileReader();
            reader.onload = (e) => {
                previewImg.src = e.target.result;
                previewWrap.classList.remove('d-none');
            };
            reader.readAsDataURL(file);
        }
    }

    // 6. Prevent Duplicate Form Submissions & Show Loading State
    document.querySelectorAll('form[data-prevent-double-submit]').forEach((form) => {
        form.addEventListener('submit', (e) => {
            if (form.dataset.submitting === 'true') {
                e.preventDefault();
                return;
            }
            if (!form.checkValidity()) {
                return;
            }
            form.dataset.submitting = 'true';
            const submitBtn = form.querySelector('button[type="submit"]');
            if (submitBtn) {
                submitBtn.disabled = true;
                const loadingLabel = submitBtn.getAttribute('data-loading-text') || 'Processing...';
                submitBtn.innerHTML = `<span class="spinner-border spinner-border-sm me-2" role="status"></span>${loadingLabel}`;
            }
        });
    });

    // 7. Password Strength Meter (Registration Page)
    const regPassword = document.getElementById('regPassword');
    const strengthBar = document.getElementById('passwordStrengthBar');
    const strengthText = document.getElementById('passwordStrengthText');
    if (regPassword && strengthBar && strengthText) {
        regPassword.addEventListener('input', () => {
            const val = regPassword.value;
            let score = 0;
            if (val.length >= 6) score += 25;
            if (val.length >= 10) score += 25;
            if (/[A-Z]/.test(val) && /[a-z]/.test(val)) score += 25;
            if (/[0-9!@#$%^&*]/.test(val)) score += 25;
            strengthBar.style.width = score + '%';
            if (score <= 25) {
                strengthBar.className = 'progress-bar bg-danger';
                strengthText.textContent = 'Weak';
            } else if (score <= 50) {
                strengthBar.className = 'progress-bar bg-warning';
                strengthText.textContent = 'Fair';
            } else if (score <= 75) {
                strengthBar.className = 'progress-bar bg-info';
                strengthText.textContent = 'Good';
            } else {
                strengthBar.className = 'progress-bar bg-success';
                strengthText.textContent = 'Strong';
            }
        });
    }
});

/**
 * Global confirmation dialog helper for destructive or admin actions
 */
function confirmAction(formId, title, message) {
    const modalEl = document.getElementById('globalConfirmModal');
    if (!modalEl || typeof bootstrap === 'undefined') {
        if (confirm(message)) {
            document.getElementById(formId).submit();
        }
        return;
    }
    document.getElementById('confirmModalTitle').textContent = title;
    document.getElementById('confirmModalMessage').textContent = message;
    const confirmBtn = document.getElementById('confirmModalSubmitBtn');
    confirmBtn.onclick = () => document.getElementById(formId).submit();
    new bootstrap.Modal(modalEl).show();
}

function confirmActionFromBtn(btn) {
    const formId = btn.getAttribute('data-form-id');
    const title = btn.getAttribute('data-confirm-title') || 'Confirm Action';
    const message = btn.getAttribute('data-confirm-message') || 'Are you sure?';
    confirmAction(formId, title, message);
}
