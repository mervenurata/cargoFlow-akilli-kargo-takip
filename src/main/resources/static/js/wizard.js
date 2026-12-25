/**
 * CargoFlow 5 Adımlı Gönderi Oluşturma Sihirbazı:
 * - Dinamik SVG Kargo Kutusu Önizlemesi
 * - Varış Şubesine Göre Akıllı Bölge/Adres/Dolap Filtrelemesi
 * - Otomatik Kullanılabilir Kupon Seçimi ve Anlık İndirim Önizlemesi
 * - PostgreSQL Tabanlı Canlı Fiyat Hesaplaması
 */
(function () {
    'use strict';

    let currentStep = 1;
    let lastPreview = null;

    document.addEventListener('DOMContentLoaded', () => {
        if (!document.getElementById('shipmentWizardForm')) return;

        showStep(1);
        bindDimensionPreview();
        bindDestinationFiltering();
        bindCouponCards();
        bindLivePricing();
        updateBoxSvg();
    });

    window.cfGoStep = function (step) {
        if (step > currentStep && !validateStep(currentStep)) {
            window.cfToast('Lütfen bu adımdaki zorunlu alanları geçerli biçimde doldurunuz.', 'error');
            return;
        }
        showStep(step);
        if (step >= 3) refreshDestinationOptions();
        if (step >= 4) refreshPricePreview();
    };

    function showStep(step) {
        currentStep = step;
        document.querySelectorAll('.cf-wizard-step').forEach(el => {
            el.style.display = parseInt(el.dataset.step, 10) === step ? 'block' : 'none';
        });
        document.querySelectorAll('.cf-wizard-pill').forEach(pill => {
            const s = parseInt(pill.dataset.step, 10);
            pill.classList.remove('active', 'completed');
            if (s === step) pill.classList.add('active');
            else if (s < step) pill.classList.add('completed');
        });
    }

    function validateStep(step) {
        const container = document.querySelector(`.cf-wizard-step[data-step="${step}"]`);
        if (!container) return true;
        let ok = true;
        container.querySelectorAll('[data-validate], [required]').forEach(el => {
            if (el.offsetParent !== null && !window.cfValidateField(el)) {
                ok = false;
            }
        });
        if (step === 3) {
            const c = document.getElementById('cikisSubeId')?.value;
            const v = document.getElementById('varisSubeId')?.value;
            if (!c || !v || c === v) {
                window.cfToast('Çıkış ve varış şubesi seçilmeli ve birbirinden farklı olmalıdır.', 'error');
                return false;
            }
            const tip = document.querySelector('input[name="teslimTipi"]:checked')?.value;
            if (tip === 'DOLAP' && !document.getElementById('dolapId')?.value) {
                window.cfToast('Lütfen varış bölgesinde uygun bir akıllı kargo dolabı seçiniz.', 'error');
                return false;
            }
            if (tip === 'ADRES') {
                const kayitli = document.getElementById('aliciAdresId')?.value;
                const yeniBolge = document.getElementById('yeniAdresBolgeId')?.value;
                const yeniAcik = document.getElementById('yeniAdresAcik')?.value?.trim();
                const yeniPosta = document.getElementById('yeniAdresPostaKodu')?.value?.trim();
                if (!kayitli && (!yeniBolge || !yeniAcik || !/^[0-9]{5}$/.test(yeniPosta || ''))) {
                    window.cfToast('Adrese teslimat için uyumlu kayıtlı adres seçiniz veya yeni adres + 5 haneli posta kodu giriniz.', 'error');
                    return false;
                }
            }
        }
        return ok;
    }

    function bindDimensionPreview() {
        ['enCm', 'boyCm', 'yukseklikCm', 'gercekAgirlikKg'].forEach(id => {
            const el = document.getElementById(id);
            if (el) {
                el.addEventListener('input', () => {
                    updateBoxSvg();
                    refreshPricePreview();
                });
            }
        });
    }

    function updateBoxSvg() {
        const en = parseFloat(document.getElementById('enCm')?.value) || 30;
        const boy = parseFloat(document.getElementById('boyCm')?.value) || 40;
        const yuk = parseFloat(document.getElementById('yukseklikCm')?.value) || 20;
        const kg = parseFloat(document.getElementById('gercekAgirlikKg')?.value) || 2.5;

        const w = Math.min(130, Math.max(46, en * 1.9));
        const d = Math.min(58, Math.max(20, boy * 0.9));
        const h = Math.min(115, Math.max(40, yuk * 2.1));

        const cx = 140 - w / 2;
        const cy = 175 - h;

        const front = document.getElementById('svgBoxFront');
        const top = document.getElementById('svgBoxTop');
        const side = document.getElementById('svgBoxSide');
        const lblEn = document.getElementById('svgLblEn');
        const lblBoy = document.getElementById('svgLblBoy');
        const lblYuk = document.getElementById('svgLblYuk');

        if (front && top && side) {
            front.setAttribute('points', `${cx},${cy} ${cx + w},${cy} ${cx + w},${cy + h} ${cx},${cy + h}`);
            top.setAttribute('points', `${cx},${cy} ${cx + d},${cy - d * 0.55} ${cx + w + d},${cy - d * 0.55} ${cx + w},${cy}`);
            side.setAttribute('points', `${cx + w},${cy} ${cx + w + d},${cy - d * 0.55} ${cx + w + d},${cy + h - d * 0.55} ${cx + w},${cy + h}`);
            if (lblEn) { lblEn.setAttribute('x', cx + w / 2); lblEn.setAttribute('y', cy + h + 18); lblEn.textContent = `En: ${en} cm`; }
            if (lblYuk) { lblYuk.setAttribute('x', cx - 10); lblYuk.setAttribute('y', cy + h / 2); lblYuk.textContent = `${yuk} cm`; }
            if (lblBoy) { lblBoy.setAttribute('x', cx + w + d / 2 + 16); lblBoy.setAttribute('y', cy - d * 0.25); lblBoy.textContent = `Boy: ${boy} cm`; }
        }

        const estDesi = Math.max(0.01, (en * boy * yuk) / 3000).toFixed(2);
        const desiBadge = document.getElementById('liveDesiPreview');
        if (desiBadge) {
            desiBadge.textContent = `${estDesi} Desi / ${kg} kg`;
        }
    }

    function bindDestinationFiltering() {
        const cikisEl = document.getElementById('cikisSubeId');
        const varisEl = document.getElementById('varisSubeId');
        const radios = document.querySelectorAll('input[name="teslimTipi"]');

        const toggleDeliveryBoxes = () => {
            const tip = document.querySelector('input[name="teslimTipi"]:checked')?.value || 'ADRES';
            document.getElementById('adresSection').style.display = tip === 'ADRES' ? 'block' : 'none';
            document.getElementById('dolapSection').style.display = tip === 'DOLAP' ? 'block' : 'none';
            document.getElementById('subeTeslimNote').style.display = tip === 'SUBE' ? 'block' : 'none';
            if (tip !== 'DOLAP') {
                const dolapSelect = document.getElementById('dolapId');
                if (dolapSelect) dolapSelect.value = '';
            }
        };

        radios.forEach(r => r.addEventListener('change', () => {
            toggleDeliveryBoxes();
            refreshDestinationOptions();
        }));
        toggleDeliveryBoxes();

        if (varisEl) {
            varisEl.addEventListener('change', () => {
                // Varış şubesi değiştiğinde eski ilçe, adres ve dolap seçimlerini otomatik temizle
                const adresSelect = document.getElementById('aliciAdresId');
                const bolgeSelect = document.getElementById('yeniAdresBolgeId');
                const dolapSelect = document.getElementById('dolapId');
                if (adresSelect) adresSelect.value = '';
                if (bolgeSelect) bolgeSelect.value = '';
                if (dolapSelect) dolapSelect.value = '';

                refreshDestinationOptions();
                refreshPricePreview();
            });
        }
        if (cikisEl) {
            cikisEl.addEventListener('change', refreshPricePreview);
        }
    }

    async function refreshDestinationOptions() {
        const varisSubeId = document.getElementById('varisSubeId')?.value;
        if (!varisSubeId) return;

        const enCm = document.getElementById('enCm')?.value || '';
        const boyCm = document.getElementById('boyCm')?.value || '';
        const yukseklikCm = document.getElementById('yukseklikCm')?.value || '';

        const params = new URLSearchParams({ varisSubeId });
        if (enCm) params.append('enCm', enCm);
        if (boyCm) params.append('boyCm', boyCm);
        if (yukseklikCm) params.append('yukseklikCm', yukseklikCm);

        try {
            const resp = await fetch(`/api/varis-secenekleri?${params.toString()}`);
            const data = await resp.json();
            if (!data.basarili) return;

            const ilInfo = document.getElementById('varisIlBadge');
            if (ilInfo) ilInfo.textContent = `${data.varisIl} / ${data.varisIlce} bölgesi için filtrelendi`;

            // 1) İlçe / Bölge dropdown'ını yalnızca varış iline göre doldur
            const bolgeSelect = document.getElementById('yeniAdresBolgeId');
            if (bolgeSelect) {
                const prev = bolgeSelect.value;
                bolgeSelect.innerHTML = '<option value="">İlçe / Bölge Seçiniz...</option>';
                (data.bolgeler || []).forEach(b => {
                    const opt = document.createElement('option');
                    opt.value = b.bolgeId;
                    opt.textContent = `${b.il} - ${b.ilce} (${b.bolgeAdi})`;
                    if (String(b.bolgeId) === String(prev)) opt.selected = true;
                    bolgeSelect.appendChild(opt);
                });
            }

            // 2) Kayıtlı adresleri yalnızca varış iline göre filtrele
            const adresSelect = document.getElementById('aliciAdresId');
            if (adresSelect) {
                const prev = adresSelect.value;
                adresSelect.innerHTML = '<option value="">Yeni Alıcı Adresi Giriniz...</option>';
                (data.adresler || []).forEach(a => {
                    const opt = document.createElement('option');
                    opt.value = a.adresId;
                    opt.textContent = `${a.baslik} — ${a.tamAdres}`;
                    if (String(a.adresId) === String(prev)) opt.selected = true;
                    adresSelect.appendChild(opt);
                });
            }

            // 3) Kargo dolaplarını varış şubesine ve paket boyutuna göre filtrele
            const dolapSelect = document.getElementById('dolapId');
            const dolapWarn = document.getElementById('dolapFitWarning');
            if (dolapSelect) {
                const prev = dolapSelect.value;
                dolapSelect.innerHTML = '<option value="">Akıllı Kargo Dolabı Seçiniz...</option>';

                if (!data.dolabaSigar) {
                    if (dolapWarn) {
                        dolapWarn.style.display = 'block';
                        dolapWarn.textContent = 'Paket hacmi 60 desiyi aştığı için akıllı kargo dolabına sığmamaktadır. Lütfen Adrese Teslim veya Şubeden Teslim seçiniz.';
                    }
                } else {
                    if (dolapWarn) dolapWarn.style.display = 'none';
                    (data.dolaplar || []).forEach(d => {
                        const opt = document.createElement('option');
                        opt.value = d.dolapId;
                        const dolu = d.bosGoz <= 0;
                        opt.disabled = dolu;
                        opt.textContent = `${d.dolapAdi} (${d.ilce}) — ${dolu ? 'KAPASİTE DOLU' : d.bosGoz + ' boş uygun göz'}`;
                        if (!dolu && String(d.dolapId) === String(prev)) opt.selected = true;
                        dolapSelect.appendChild(opt);
                    });
                    if ((data.dolaplar || []).length === 0 && dolapWarn) {
                        dolapWarn.style.display = 'block';
                        dolapWarn.textContent = `${data.varisIl} varış şubesinde bu paket ölçülerine uygun boş kargo dolabı bulunamadı.`;
                    }
                }
            }
        } catch (err) {
            console.warn('Varış seçenekleri yüklenemedi', err);
        }
    }

    function bindCouponCards() {
        const input = document.getElementById('kuponKodu');
        document.querySelectorAll('.cf-use-coupon-btn').forEach(btn => {
            btn.addEventListener('click', () => {
                const code = btn.dataset.code;
                const card = btn.closest('.cf-coupon-card');
                const alreadySelected = card.classList.contains('selected');

                document.querySelectorAll('.cf-coupon-card').forEach(c => {
                    c.classList.remove('selected');
                    const b = c.querySelector('.cf-use-coupon-btn');
                    if (b) {
                        b.className = 'btn btn-sm btn-cf-primary cf-use-coupon-btn';
                        b.textContent = 'Kuponu Kullan';
                    }
                });

                if (alreadySelected) {
                    if (input) input.value = '';
                    window.cfToast('İndirim kuponu kaldırıldı.', 'info');
                } else {
                    if (input) input.value = code;
                    card.classList.add('selected');
                    btn.className = 'btn btn-sm btn-outline-danger cf-use-coupon-btn';
                    btn.textContent = 'Kaldır';
                    window.cfToast(`${code} indirim kuponu seçildi.`, 'success');
                }
                refreshPricePreview();
            });
        });

        const applyManual = document.getElementById('btnApplyCoupon');
        if (applyManual) {
            applyManual.addEventListener('click', refreshPricePreview);
        }
    }

    function bindLivePricing() {
        ['oncelikStandart', 'oncelikHizli', 'sigortaSecildi', 'beyanEdilenDeger'].forEach(id => {
            const el = document.getElementById(id);
            if (el) el.addEventListener('change', refreshPricePreview);
        });
        const valInput = document.getElementById('beyanEdilenDeger');
        if (valInput) valInput.addEventListener('input', refreshPricePreview);
    }

    async function refreshPricePreview() {
        const cikisSubeId = document.getElementById('cikisSubeId')?.value;
        const varisSubeId = document.getElementById('varisSubeId')?.value;
        const enCm = document.getElementById('enCm')?.value;
        const boyCm = document.getElementById('boyCm')?.value;
        const yukseklikCm = document.getElementById('yukseklikCm')?.value;
        const agirlikKg = document.getElementById('gercekAgirlikKg')?.value;

        if (!cikisSubeId || !varisSubeId || cikisSubeId === varisSubeId || !enCm || !boyCm || !yukseklikCm || !agirlikKg) {
            return;
        }

        const oncelik = document.querySelector('input[name="oncelik"]:checked')?.value || 'STANDART';
        const sigortaSecildi = document.getElementById('sigortaSecildi')?.checked ? 'true' : 'false';
        const beyanEdilenDeger = document.getElementById('beyanEdilenDeger')?.value || '0';
        const kuponKodu = document.getElementById('kuponKodu')?.value?.trim() || '';

        const params = new URLSearchParams({
            cikisSubeId, varisSubeId, enCm, boyCm, yukseklikCm, agirlikKg,
            oncelik, sigortaSecildi, beyanEdilenDeger, kuponKodu
        });

        try {
            const resp = await fetch(`/api/fiyat-onizle?${params.toString()}`);
            const data = await resp.json();
            if (!resp.ok || !data.basarili) return;

            const v = data.veri;
            lastPreview = v;

            setText('sumDesi', `${Number(v.desi).toFixed(2)} Desi`);
            setText('sumBazAgirlik', `${Number(v.bazAgirlik).toFixed(2)} (${v.kullanilanAgirlikTipi === 'DESI' ? 'Desi Bazlı' : 'Gerçek Ağırlık'})`);
            setText('sumMesafe', `${Number(v.mesafeKm).toFixed(0)} km`);
            setText('sumAraTutar', fmtMoney(v.araTutar));
            setText('sumIndirim', '-' + fmtMoney(v.indirimTutari));
            setText('sumSigorta', fmtMoney(v.sigortaBedeli));
            setText('sumToplam', fmtMoney(v.toplamTutar));
            setText('sumTahmini', v.tahminiTeslim ? new Date(v.tahminiTeslim).toLocaleString('tr-TR', { dateStyle: 'medium', timeStyle: 'short' }) : '-');

            // Kupon kartlarındaki tahmini indirim tutarlarını güncelle
            document.querySelectorAll('.cf-coupon-discount-amount').forEach(span => {
                const oran = parseFloat(span.dataset.oran || '0');
                const tutar = (Number(v.araTutar) * oran / 100);
                span.textContent = fmtMoney(tutar) + ' indirim';
            });

            const kMsg = document.getElementById('couponPreviewFeedback');
            if (kMsg) {
                if (kuponKodu) {
                    kMsg.style.display = 'block';
                    kMsg.className = v.kuponGecerli ? 'small text-success fw-semibold mt-2' : 'small text-danger fw-semibold mt-2';
                    kMsg.textContent = v.kuponMesaj || '';
                } else {
                    kMsg.style.display = 'none';
                }
            }
        } catch (err) {
            console.warn('Fiyat önizleme hatası', err);
        }
    }

    function setText(id, val) {
        const el = document.getElementById(id);
        if (el) el.textContent = val;
    }

    function fmtMoney(num) {
        return Number(num || 0).toLocaleString('tr-TR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' TL';
    }
})();
