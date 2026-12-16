package br.edu.utfpr.edufeed.vlm.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

/**
 * Calcula {@code cost_equivalent_usd} quando o preço do modelo por milhão de tokens está configurado
 * ({@code edufeed.vlm.prices.<modelo>.input/output}); tokens de raciocínio contam como saída (Spec 13).
 */
@Component
public class VlmCostCalculator {

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");

    private final VlmProperties properties;

    public VlmCostCalculator(VlmProperties properties) {
        this.properties = properties;
    }

    public BigDecimal calculateEquivalentUsd(
            String model,
            Integer tokensIn,
            Integer tokensOut,
            Integer tokensThinking) {
        if (model == null || tokensIn == null) {
            return null;
        }
        VlmProperties.ModelPriceConfig price = properties.getPrices().get(model);
        if (price == null || price.getInput() == null || price.getOutput() == null) {
            return null;
        }
        long outTotal = (long) (tokensOut != null ? tokensOut : 0)
                + (long) (tokensThinking != null ? tokensThinking : 0);

        BigDecimal inputCost = price.getInput().multiply(BigDecimal.valueOf(tokensIn));
        BigDecimal outputCost = price.getOutput().multiply(BigDecimal.valueOf(outTotal));
        return inputCost.add(outputCost).divide(ONE_MILLION, 6, RoundingMode.HALF_UP);
    }
}
