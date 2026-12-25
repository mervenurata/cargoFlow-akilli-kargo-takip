/**
 * CargoFlow İnteraktif Akıllı Kargo Dolabı ve PIN Doğrulama Animasyonu
 */
(function () {
    'use strict';

    window.cfInspectLockerDoor = function (el) {
        const panel = document.getElementById('lockerDetailPanel');
        if (!panel) return;
        const kod = el.dataset.kod;
        const boyut = el.dataset.boyut;
        const durum = el.dataset.durum;
        const takip = el.dataset.takip || '-';
        const alici = el.dataset.alici || '-';

        const durumEtiket = { BOS: 'Boş (Kullanıma Hazır)', DOLU: 'Dolu (Paket İçeride)', REZERVE: 'Rezerve Edildi', PASIF: 'Bakımda / Pasif' };
        const boyutEtiket = { KUCUK: 'Küçük Göz (≤ 5 Desi)', ORTA: 'Orta Göz (5–20 Desi)', BUYUK: 'Büyük Göz (20–60 Desi)' };

        panel.innerHTML = `
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h6 class="fw-bold mb-0"><i class="bi bi-grid-3x3-gap-fill text-warning me-2"></i>Göz ${kod}</h6>
                <span class="cf-badge ${durum === 'BOS' ? 'cf-badge-success' : durum === 'DOLU' ? 'cf-badge-danger' : durum === 'REZERVE' ? 'cf-badge-orange' : 'cf-badge-neutral'}">
                    ${durumEtiket[durum] || durum}
                </span>
            </div>
            <div class="small">
                <div class="d-flex justify-content-between py-2 border-bottom">
                    <span class="text-muted">Göz Boyutu</span>
                    <span class="fw-semibold">${boyutEtiket[boyut] || boyut}</span>
                </div>
                <div class="d-flex justify-content-between py-2 border-bottom">
                    <span class="text-muted">Bağlı Takip No</span>
                    <span class="fw-semibold">${takip}</span>
                </div>
                <div class="d-flex justify-content-between py-2">
                    <span class="text-muted">Alıcı</span>
                    <span class="fw-semibold">${alici}</span>
                </div>
            </div>
        `;
    };

    window.cfCollectWithPin = async function (gonderiId) {
        const pinInput = document.getElementById('dolapPinInput');
        const feedback = document.getElementById('dolapPinFeedback');
        const doorPreview = document.getElementById('pinDoorVisual');
        const btn = document.getElementById('btnPinCollect');

        const pin = (pinInput?.value || '').trim();
        if (!/^[0-9]{6}$/.test(pin)) {
            if (pinInput) {
                pinInput.classList.add('cf-field-invalid', 'cf-shake');
                setTimeout(() => pinInput.classList.remove('cf-shake'), 450);
            }
            if (feedback) {
                feedback.className = 'small text-danger mt-2 fw-semibold';
                feedback.textContent = 'Lütfen 6 haneli sayısal teslim alma PIN kodunu giriniz.';
            }
            return;
        }

        if (btn) {
            btn.disabled = true;
            btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Doğrulanıyor...';
        }

        try {
            const params = new URLSearchParams();
            params.append('pin', pin);
            const resp = await fetch(`/api/dolap/${gonderiId}/teslim-al`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    ...window.cfCsrfHeader()
                },
                body: params.toString()
            });
            const data = await resp.json();

            if (!resp.ok || !data.basarili) {
                if (pinInput) {
                    pinInput.classList.add('cf-field-invalid', 'cf-shake');
                    setTimeout(() => pinInput.classList.remove('cf-shake'), 450);
                }
                if (feedback) {
                    feedback.className = 'small text-danger mt-2 fw-semibold';
                    feedback.textContent = data.mesaj || 'PIN kodu hatalı.';
                }
                window.cfToast(data.mesaj || 'PIN doğrulaması başarısız.', 'error');
                if (btn) {
                    btn.disabled = false;
                    btn.innerHTML = '<i class="bi bi-unlock-fill me-2"></i>Kapağı Aç ve Teslim Al';
                }
                return;
            }

            // Doğru PIN! Dolap kapağı açılma animasyonunu çalıştır
            if (pinInput) {
                pinInput.classList.remove('cf-field-invalid');
                pinInput.classList.add('cf-field-valid');
            }
            if (doorPreview) {
                doorPreview.classList.add('door-opening');
            }
            if (feedback) {
                feedback.className = 'small text-success mt-2 fw-bold cf-check-pop';
                feedback.innerHTML = '<i class="bi bi-check-circle-fill me-1"></i>' + data.mesaj;
            }
            window.cfToast(data.mesaj, 'success');
            setTimeout(() => window.location.reload(), 1800);
        } catch (err) {
            window.cfToast('İşlem sırasında bir hata oluştu.', 'error');
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="bi bi-unlock-fill me-2"></i>Kapağı Aç ve Teslim Al';
            }
        }
    };
})();
