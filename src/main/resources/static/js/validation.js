/**
 * CargoFlow Canlı Form Doğrulama ve Türkiye Telefon Numarası Formatlayıcı (5XX-XXX-XXXX)
 */
(function () {
    'use strict';

    const PHONE_REGEX = /^5[0-9]{2}-[0-9]{3}-[0-9]{4}$/;
    const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
    const POSTAL_REGEX = /^[0-9]{5}$/;
    const PLATE_REGEX = /^(0[1-9]|[1-7][0-9]|8[0-1]) [A-Z]{1,3} [0-9]{2,4}$/;

    /**
     * +90 veya 0 ile başlayan numaraları temizler ve 5XX-XXX-XXXX biçimine getirir.
     */
    window.cfFormatTurkishPhone = function (raw) {
        let digits = (raw || '').replace(/\D/g, '');
        if (digits.startsWith('90') && digits.length >= 12) {
            digits = digits.substring(2);
        } else if (digits.startsWith('0') && digits.length >= 11) {
            digits = digits.substring(1);
        }
        digits = digits.substring(0, 10);
        if (digits.length > 6) {
            return `${digits.substring(0, 3)}-${digits.substring(3, 6)}-${digits.substring(6)}`;
        } else if (digits.length > 3) {
            return `${digits.substring(0, 3)}-${digits.substring(3)}`;
        }
        return digits;
    };

    function setFieldState(input, isValid, errorMsg) {
        let errEl = input.parentElement.querySelector('.cf-error-text');
        if (!errEl && input.closest('.mb-3, .col-md-6, .col-md-4, .col-md-12, .col-12')) {
            errEl = input.closest('.mb-3, .col-md-6, .col-md-4, .col-md-12, .col-12').querySelector('.cf-error-text');
        }
        if (isValid) {
            input.classList.remove('cf-field-invalid');
            if (input.value.trim() !== '') input.classList.add('cf-field-valid');
            else input.classList.remove('cf-field-valid');
            if (errEl) { errEl.classList.remove('show'); }
        } else {
            input.classList.remove('cf-field-valid');
            input.classList.add('cf-field-invalid');
            if (errEl) {
                if (errorMsg) errEl.textContent = errorMsg;
                errEl.classList.add('show');
            }
        }
        return isValid;
    }

    window.cfValidateField = function (input) {
        if (!input || input.disabled) return true;
        const val = (input.value || '').trim();
        const type = input.dataset.validate;
        const required = input.hasAttribute('required');

        if (!val) {
            if (required) {
                return setFieldState(input, false, input.dataset.errorRequired || 'Bu alan boş bırakılamaz.');
            }
            input.classList.remove('cf-field-valid', 'cf-field-invalid');
            return true;
        }

        if (type === 'phone') {
            const formatted = window.cfFormatTurkishPhone(val);
            input.value = formatted;
            return setFieldState(input, PHONE_REGEX.test(formatted),
                'Lütfen telefon numaranızı 532-123-4567 formatında giriniz.');
        }

        if (type === 'email') {
            return setFieldState(input, EMAIL_REGEX.test(val),
                'Lütfen geçerli bir e-posta adresi giriniz (Örn: ahmet@example.com).');
        }

        if (type === 'nodigits') {
            return setFieldState(input, !/\d/.test(val) && val.length >= 2,
                'Ad ve soyad alanları rakam içeremez.');
        }

        if (type === 'positive') {
            const num = parseFloat(val.replace(',', '.'));
            return setFieldState(input, !isNaN(num) && num > 0,
                'Lütfen sıfırdan büyük geçerli bir sayı giriniz.');
        }

        if (type === 'nonnegative') {
            const num = parseFloat(val.replace(',', '.'));
            return setFieldState(input, !isNaN(num) && num >= 0,
                'Bu değer negatif olamaz.');
        }

        if (type === 'postal') {
            return setFieldState(input, POSTAL_REGEX.test(val),
                'Posta kodu 5 rakamdan oluşmalıdır (Örn: 06490).');
        }

        if (type === 'plate') {
            const clean = val.toUpperCase().replace(/\s+/g, ' ');
            input.value = clean;
            return setFieldState(input, PLATE_REGEX.test(clean),
                'Lütfen geçerli bir Türkiye araç plakası giriniz (Örn: 06 CF 123).');
        }

        if (type === 'password') {
            return setFieldState(input, val.length >= 8,
                'Şifreniz en az 8 karakter olmalıdır.');
        }

        if (type === 'password-confirm') {
            const target = document.getElementById(input.dataset.matchTarget || 'sifre');
            return setFieldState(input, target && val === target.value,
                'Şifre tekrar alanı ana şifreyle eşleşmelidir.');
        }

        return setFieldState(input, true);
    };

    document.addEventListener('DOMContentLoaded', () => {
        // Telefon inputlarında harf engelleme ve anlık tire ekleme
        document.querySelectorAll('input[data-validate="phone"]').forEach(input => {
            input.addEventListener('input', () => {
                input.value = window.cfFormatTurkishPhone(input.value);
                if (input.value.length >= 12) window.cfValidateField(input);
            });
            input.addEventListener('blur', () => window.cfValidateField(input));
        });

        // Diğer tüm doğrulamalı alanlar
        document.querySelectorAll('[data-validate]:not([data-validate="phone"])').forEach(input => {
            input.addEventListener('blur', () => window.cfValidateField(input));
            input.addEventListener('input', () => {
                if (input.classList.contains('cf-field-invalid') || input.dataset.validate === 'password-confirm') {
                    window.cfValidateField(input);
                }
            });
        });

        // Form submit doğrulama kilidi
        document.querySelectorAll('form[data-cf-validate]').forEach(form => {
            form.addEventListener('submit', (e) => {
                let allValid = true;
                form.querySelectorAll('[data-validate], [required]').forEach(el => {
                    if (el.offsetParent !== null && !window.cfValidateField(el)) {
                        allValid = false;
                    }
                });
                if (!allValid) {
                    e.preventDefault();
                    window.cfToast('Lütfen kırmızı ile işaretlenen alanları düzeltiniz.', 'error');
                }
            });
        });
    });
})();
