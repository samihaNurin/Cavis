package jar;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tariff_rates")
public class TariffRate {

    @Id
    @Column(length = 8)
    private String hsCode;

    @Column(length = 4000)
    private String description;

    @Column(precision = 19, scale = 6)
    private BigDecimal customsDuty;

    @Column(precision = 19, scale = 6)
    private BigDecimal supplementaryDuty;

    @Column(precision = 19, scale = 6)
    private BigDecimal vat;

    @Column(precision = 19, scale = 6)
    private BigDecimal advanceIncomeTax;

    @Column(precision = 19, scale = 6)
    private BigDecimal regulatoryDuty;

    @Column(precision = 19, scale = 6)
    private BigDecimal advanceTax;

    @Column(precision = 19, scale = 6)
    private BigDecimal totalTaxIncidence;

    private String fiscalYear;
    private Integer sourcePage;
    private String calculationStatus;

    public TariffRate() {
    }

    public TariffRate(
            String hsCode,
            String description,
            BigDecimal customsDuty,
            BigDecimal supplementaryDuty,
            BigDecimal vat,
            BigDecimal advanceIncomeTax,
            BigDecimal regulatoryDuty,
            BigDecimal advanceTax,
            BigDecimal totalTaxIncidence,
            String fiscalYear,
            Integer sourcePage,
            String calculationStatus) {

        this.hsCode = hsCode;
        this.description = description;
        this.customsDuty = customsDuty;
        this.supplementaryDuty = supplementaryDuty;
        this.vat = vat;
        this.advanceIncomeTax = advanceIncomeTax;
        this.regulatoryDuty = regulatoryDuty;
        this.advanceTax = advanceTax;
        this.totalTaxIncidence = totalTaxIncidence;
        this.fiscalYear = fiscalYear;
        this.sourcePage = sourcePage;
        this.calculationStatus = calculationStatus;
    }

    public String getHsCode() {
        return hsCode;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getCustomsDuty() {
        return customsDuty;
    }

    public BigDecimal getSupplementaryDuty() {
        return supplementaryDuty;
    }

    public BigDecimal getVat() {
        return vat;
    }

    public BigDecimal getAdvanceIncomeTax() {
        return advanceIncomeTax;
    }

    public BigDecimal getRegulatoryDuty() {
        return regulatoryDuty;
    }

    public BigDecimal getAdvanceTax() {
        return advanceTax;
    }

    public BigDecimal getTotalTaxIncidence() {
        return totalTaxIncidence;
    }

    public String getFiscalYear() {
        return fiscalYear;
    }

    public Integer getSourcePage() {
        return sourcePage;
    }

    public String getCalculationStatus() {
        return calculationStatus;
    }
}