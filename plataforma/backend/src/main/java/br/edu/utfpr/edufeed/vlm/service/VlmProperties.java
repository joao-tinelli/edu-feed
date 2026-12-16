package br.edu.utfpr.edufeed.vlm.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "edufeed.vlm")
public class VlmProperties {

    public static class ModelQuotaConfig {
        private String label;
        private int rpm = 30;
        private int tpm = 16000;
        private int rpd = 14400;
        private String thinkingLevel = "minimal";
        private String mediaResolution;

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public int getRpm() {
            return rpm;
        }

        public void setRpm(int rpm) {
            this.rpm = rpm;
        }

        public int getTpm() {
            return tpm;
        }

        public void setTpm(int tpm) {
            this.tpm = tpm;
        }

        public int getRpd() {
            return rpd;
        }

        public void setRpd(int rpd) {
            this.rpd = rpd;
        }

        public String getThinkingLevel() {
            return thinkingLevel;
        }

        public void setThinkingLevel(String thinkingLevel) {
            this.thinkingLevel = thinkingLevel;
        }

        public String getMediaResolution() {
            return mediaResolution;
        }

        public void setMediaResolution(String mediaResolution) {
            this.mediaResolution = mediaResolution;
        }
    }

    public static class ModelPriceConfig {
        private BigDecimal input;
        private BigDecimal output;

        public BigDecimal getInput() {
            return input;
        }

        public void setInput(BigDecimal input) {
            this.input = input;
        }

        public BigDecimal getOutput() {
            return output;
        }

        public void setOutput(BigDecimal output) {
            this.output = output;
        }
    }

    private String provider = "gemini";
    private String readerModel = "gemma-4-31b-it";
    private String feedbackModel = "gemma-4-31b-it";
    private String draftModel = "gemma-4-31b-it";
    private Map<String, ModelQuotaConfig> models = new LinkedHashMap<>();
    private Map<String, ModelPriceConfig> prices = new LinkedHashMap<>();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getReaderModel() {
        return readerModel;
    }

    public void setReaderModel(String readerModel) {
        this.readerModel = readerModel;
    }

    public String getFeedbackModel() {
        return feedbackModel;
    }

    public void setFeedbackModel(String feedbackModel) {
        this.feedbackModel = feedbackModel;
    }

    public String getDraftModel() {
        return draftModel;
    }

    public void setDraftModel(String draftModel) {
        this.draftModel = draftModel;
    }

    public Map<String, ModelQuotaConfig> getModels() {
        return models;
    }

    public void setModels(Map<String, ModelQuotaConfig> models) {
        this.models = models;
    }

    public Map<String, ModelPriceConfig> getPrices() {
        return prices;
    }

    public void setPrices(Map<String, ModelPriceConfig> prices) {
        this.prices = prices;
    }
}
