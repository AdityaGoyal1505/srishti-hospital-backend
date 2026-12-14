
package com.example.Hospital.Service;

import com.example.Hospital.exception.OtpDeliveryException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Slf4j
@Service
@Profile("!local")
public class WhatsAppCloudApiSender implements OtpDeliveryService {

    private final RestClient whatsAppRestClient;
    private final String apiVersion;
    private final String phoneNumberId;
    private final String otpTemplateName;
    private final String templateLanguage;

    public WhatsAppCloudApiSender(
            RestClient whatsAppRestClient,
            @Value("${whatsapp.api.version}") String apiVersion,
            @Value("${whatsapp.api.phone-number-id}") String phoneNumberId,
            @Value("${whatsapp.api.otp-template-name}") String otpTemplateName,
            @Value("${whatsapp.api.template-language:en_US}") String templateLanguage) {

        this.whatsAppRestClient = whatsAppRestClient;
        this.apiVersion = apiVersion;
        this.phoneNumberId = phoneNumberId;
        this.otpTemplateName = otpTemplateName;
        this.templateLanguage = templateLanguage;
    }

    @Override
    public void sendOtp(String phone, String otp) {

        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "to", phone.startsWith("+") ? phone.substring(1) : phone,
                "type", "template",
                "template", Map.of(
                        "name", otpTemplateName,
                        "language", Map.of(
                                "code", templateLanguage
                        ),
                        "components", new Object[]{
                                // OTP in the message body
                                Map.of(
                                        "type", "body",
                                        "parameters", new Object[]{
                                                Map.of(
                                                        "type", "text",
                                                        "text", otp
                                                )
                                        }
                                ),

                                // OTP in the dynamic URL button
                                Map.of(
                                        "type", "button",
                                        "sub_type", "url",
                                        "index", "0",
                                        "parameters", new Object[]{
                                                Map.of(
                                                        "type", "text",
                                                        "text", otp
                                                )
                                        }
                                )
                        }
                )
        );
        try {
            whatsAppRestClient.post()
                    .uri("/{version}/{phoneNumberId}/messages",
                            apiVersion, phoneNumberId)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            log.error("WhatsApp OTP delivery failed for phone={}: status={}, body={}",
                    phone, ex.getStatusCode(), ex.getResponseBodyAsString(), ex);
            throw new OtpDeliveryException(
                    "Unable to send WhatsApp verification message (provider status "
                            + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString(),
                    ex
            );
        } catch (RuntimeException ex) {
            log.error("WhatsApp OTP delivery failed for phone={}: {}", phone, ex.getMessage(), ex);
            throw new OtpDeliveryException(
                    "Unable to send WhatsApp verification message: " + ex.getMessage(),
                    ex
            );
        }
    }
}
