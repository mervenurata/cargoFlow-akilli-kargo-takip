/**
 * CargoFlow Genel Arayüz Yönetimi: Tema Değiştirme, Animasyonlu Sayaçlar, Toast Bildirimleri
 */
(function () {
    'use strict';

    // 1. Açık / Koyu Tema Yönetimi
    const savedTheme = localStorage.getItem('cargoflow-theme') || 'light';
    document.documentElement.setAttribute('data-theme', savedTheme);

    document.addEventListener('DOMContentLoaded', () => {
        const themeBtn = document.getElementById('cfThemeToggle');
        const updateIcon = () => {
            if (!themeBtn) return;
            const dark = document.documentElement.getAttribute('data-theme') === 'dark';
            themeBtn.innerHTML = dark
                ? '<i class="bi bi-sun-fill"></i>'
                : '<i class="bi bi-moon-stars-fill"></i>';
            themeBtn.title = dark ? 'Açık Temaya Geç' : 'Koyu Temaya Geç';
        };
        updateIcon();

        if (themeBtn) {
            themeBtn.addEventListener('click', () => {
                const current = document.documentElement.getAttribute('data-theme');
                const next = current === 'dark' ? 'light' : 'dark';
                document.documentElement.setAttribute('data-theme', next);
                localStorage.setItem('cargoflow-theme', next);
                updateIcon();
            });
        }

        // 2. Mobil Sidebar Aç/Kapat
        const menuBtn = document.getElementById('cfMenuToggle');
        const sidebar = document.getElementById('cfSidebar');
        if (menuBtn && sidebar) {
            menuBtn.addEventListener('click', () => sidebar.classList.toggle('open'));
        }

        // 3. Animasyonlu KPI Sayaçları
        document.querySelectorAll('[data-count-target]').forEach(el => {
            const target = parseFloat(el.getAttribute('data-count-target'));
            if (isNaN(target)) return;
            const isDecimal = el.getAttribute('data-count-decimal') === 'true';
            const suffix = el.getAttribute('data-count-suffix') || '';
            const duration = 700;
            const start = performance.now();

            const step = (now) => {
                const progress = Math.min((now - start) / duration, 1);
                const eased = 1 - Math.pow(1 - progress, 3);
                const val = target * eased;
                el.textContent = (isDecimal
                    ? val.toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
                    : Math.round(val).toLocaleString('tr-TR')) + suffix;
                if (progress < 1) requestAnimationFrame(step);
            };
            requestAnimationFrame(step);
        });

        // 4. Sunucu flash mesajlarını otomatik toast olarak göster
        document.querySelectorAll('[data-cf-flash]').forEach(node => {
            const type = node.getAttribute('data-cf-flash');
            const msg = node.textContent.trim();
            if (msg) window.cfToast(msg, type);
            node.remove();
        });
    });

    // Global Toast Bildirim Yardımcısı
    window.cfToast = function (message, type = 'info') {
        let container = document.getElementById('cfToastContainer');
        if (!container) {
            container = document.createElement('div');
            container.id = 'cfToastContainer';
            container.className = 'cf-toast-container';
            document.body.appendChild(container);
        }
        const iconMap = {
            success: '<i class="bi bi-check-circle-fill text-success fs-5"></i>',
            error: '<i class="bi bi-exclamation-octagon-fill text-danger fs-5"></i>',
            warning: '<i class="bi bi-exclamation-triangle-fill text-warning fs-5"></i>',
            info: '<i class="bi bi-info-circle-fill text-primary fs-5"></i>'
        };
        const toast = document.createElement('div');
        toast.className = `cf-toast ${type}`;
        toast.innerHTML = `
            ${iconMap[type] || iconMap.info}
            <div class="flex-grow-1 small fw-medium">${escapeHtml(message)}</div>
            <button type="button" class="btn-close btn-sm" aria-label="Kapat"></button>
        `;
        toast.querySelector('.btn-close').addEventListener('click', () => toast.remove());
        container.appendChild(toast);
        setTimeout(() => {
            toast.style.opacity = '0';
            toast.style.transition = 'opacity 0.3s ease';
            setTimeout(() => toast.remove(), 300);
        }, 5200);
    };

    window.cfCsrfHeader = function () {
        const token = document.querySelector('meta[name="_csrf"]')?.content;
        const header = document.querySelector('meta[name="_csrf_header"]')?.content;
        return token && header ? { [header]: token } : {};
    };

    function escapeHtml(text) {
        const div = document.createElement('div');
        div.textContent = text;
        return div.innerHTML;
    }
})();
