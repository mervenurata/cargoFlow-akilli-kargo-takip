package com.cargoflow.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Sigorta {
    private Long sigortaId;
    private Long gonderiId;
    private BigDecimal beyanEdilenDeger;
    private BigDecimal sigortaBedeli;
    private LocalDateTime kapsamBaslangic;

    public Long getSigortaId() { return sigortaId; }
    public void setSigortaId(Long sigortaId) { this.sigortaId = sigortaId; }
    public Long getGonderiId() { return gonderiId; }
    public void setGonderiId(Long gonderiId) { this.gonderiId = gonderiId; }
    public BigDecimal getBeyanEdilenDeger() { return beyanEdilenDeger; }
    public void setBeyanEdilenDeger(BigDecimal beyanEdilenDeger) { this.beyanEdilenDeger = beyanEdilenDeger; }
    public BigDecimal getSigortaBedeli() { return sigortaBedeli; }
    public void setSigortaBedeli(BigDecimal sigortaBedeli) { this.sigortaBedeli = sigortaBedeli; }
    public LocalDateTime getKapsamBaslangic() { return kapsamBaslangic; }
    public void setKapsamBaslangic(LocalDateTime kapsamBaslangic) { this.kapsamBaslangic = kapsamBaslangic; }
}
