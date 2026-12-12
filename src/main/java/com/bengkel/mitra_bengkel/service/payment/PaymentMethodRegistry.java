package com.bengkel.mitra_bengkel.service.payment;

import com.bengkel.mitra_bengkel.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry metode pembayaran. Spring meng-inject seluruh PaymentMethodHandler;
 * menambah metode baru cukup dengan mendaftarkan @Component baru (docs §16.1).
 */
@Component
public class PaymentMethodRegistry {

    private final Map<String, PaymentMethodHandler> handlers;

    public PaymentMethodRegistry(List<PaymentMethodHandler> handlerList) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(PaymentMethodHandler::kode, Function.identity()));
    }

    public PaymentMethodHandler get(String metode) {
        PaymentMethodHandler handler = metode == null ? null : handlers.get(metode.toUpperCase());
        if (handler == null) {
            throw new BusinessException("Metode pembayaran tidak didukung: " + metode);
        }
        return handler;
    }
}
