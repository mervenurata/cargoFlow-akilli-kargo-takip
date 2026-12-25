/**
 * CargoFlow Animasyonlu Kurye Dağıtıma Çıkarma Ekranı
 * Animasyon yalnızca backend veri tabanı işlemi başarıyla tamamlandığında başlar.
 * Gerçek GPS yerine görsel simülasyon olduğu ekranda açıkça belirtilir.
 */
(function () {
    'use strict';

    window.cfTriggerDispatch = async function (gonderiId, cikisSube, varisSube, takipNo) {
        const btn = document.getElementById('btnDispatchAnimated');
        const noteInput = document.getElementById('durumAciklamaInput');
        const aciklama = noteInput ? noteInput.value.trim() : 'Gönderi kurye ile dağıtıma çıkarıldı.';

        if (btn) {
            btn.disabled = true;
            btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>İşleniyor...';
        }

        try {
            const params = new URLSearchParams();
            params.append('yeniDurum', 'DAGITIMDA');
            params.append('aciklama', aciklama || 'Gönderi kurye ile dağıtıma çıkarıldı.');

            const resp = await fetch(`/api/gonderi/${gonderiId}/durum`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    ...window.cfCsrfHeader()
                },
                body: params.toString()
            });

            const data = await resp.json();
            if (!resp.ok || !data.basarili) {
                window.cfToast(data.mesaj || 'Gönderi dağıtıma çıkarılamadı.', 'error');
                if (btn) {
                    btn.disabled = false;
                    btn.innerHTML = '<i class="bi bi-bicycle me-2"></i>Dağıtıma Çıkar';
                }
                return;
            }

            // Backend işlemi başarılı! Şimdi animasyonlu rota penceresini aç ve oynat.
            window.cfToast(data.mesaj || 'Gönderi dağıtıma çıkarıldı!', 'success');
            openRouteAnimationModal(cikisSube, varisSube, takipNo);

        } catch (err) {
            window.cfToast('Bağlantı sırasında bir sorun oluştu. Lütfen tekrar deneyiniz.', 'error');
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="bi bi-bicycle me-2"></i>Dağıtıma Çıkar';
            }
        }
    };

    function openRouteAnimationModal(cikis, varis, takipNo) {
        const modalEl = document.getElementById('dispatchRouteModal');
        if (!modalEl) {
            setTimeout(() => window.location.reload(), 900);
            return;
        }
        const elCikis = modalEl.querySelector('#routeOriginLabel');
        const elVaris = modalEl.querySelector('#routeDestLabel');
        const elTakip = modalEl.querySelector('#routeTrackLabel');
        const motor = modalEl.querySelector('#animatedMotoGroup');
        const progressText = modalEl.querySelector('#routeAnimStatus');

        if (elCikis) elCikis.textContent = cikis || 'Çıkış Şubesi';
        if (elVaris) elVaris.textContent = varis || 'Varış Şubesi';
        if (elTakip) elTakip.textContent = takipNo || '';

        const modal = new bootstrap.Modal(modalEl);
        modal.show();

        // SVG kurye motorunu rota boyunca ilerlet (4 aşamalı akıcı simülasyon)
        if (motor) {
            motor.style.transition = 'none';
            motor.setAttribute('transform', 'translate(45, 132)');
            requestAnimationFrame(() => {
                setTimeout(() => {
                    motor.style.transition = 'transform 1.1s ease-in-out';
                    motor.setAttribute('transform', 'translate(220, 72)');
                    if (progressText) progressText.textContent = 'Ara transfer noktasından geçiliyor...';
                }, 250);
                setTimeout(() => {
                    motor.style.transition = 'transform 1.2s ease-in-out';
                    motor.setAttribute('transform', 'translate(415, 128)');
                    if (progressText) progressText.textContent = 'Varış şubesinden dağıtım bölgesine çıkış yapıldı...';
                }, 1450);
                setTimeout(() => {
                    motor.style.transition = 'transform 1.2s ease-out';
                    motor.setAttribute('transform', 'translate(575, 86)');
                    if (progressText) {
                        progressText.innerHTML = '<i class="bi bi-check-circle-fill text-success me-1"></i>Kurye teslimat adresine doğru yolda! (Teslimat, alıcıya ulaşıldığında ayrıca onaylanacaktır.)';
                    }
                }, 2750);
            });
        }

        modalEl.addEventListener('hidden.bs.modal', () => {
            window.location.reload();
        }, { once: true });
    }
})();
