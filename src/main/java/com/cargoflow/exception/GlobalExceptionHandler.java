package com.cargoflow.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tüm web ve JSON uç noktalarındaki hataları yakalar.
 * Kullanıcıya hiçbir zaman teknik yığın izi veya ham veri tabanı hatası gösterilmez.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final DatabaseErrorTranslator errorTranslator;

    public GlobalExceptionHandler(DatabaseErrorTranslator errorTranslator) {
        this.errorTranslator = errorTranslator;
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String accept = request.getHeader("Accept");
        return (uri != null && uri.startsWith("/api/"))
                || (accept != null && accept.contains("application/json"));
    }

    @ExceptionHandler(BusinessException.class)
    public Object handleBusiness(BusinessException ex, HttpServletRequest req, Model model) {
        if (isApiRequest(req)) {
            return ResponseEntity.badRequest().body(Map.of("basarili", false, "mesaj", ex.getMessage()));
        }
        model.addAttribute("hataBaslik", "İşlem Gerçekleştirilemedi");
        model.addAttribute("hataMesaj", ex.getMessage());
        return "error/hata";
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest req,
                                 HttpServletResponse res, Model model) {
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("basarili", false, "mesaj", ex.getMessage()));
        }
        res.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("hataBaslik", "Kayıt Bulunamadı");
        model.addAttribute("hataMesaj", ex.getMessage());
        return "error/hata";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handlePageNotFound(NoResourceFoundException ex, HttpServletRequest req,
                                     HttpServletResponse res, Model model) {
        String msg = "Aradığınız sayfa bulunamadı.";
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("basarili", false, "mesaj", msg));
        }
        res.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("hataBaslik", "Sayfa Bulunamadı");
        model.addAttribute("hataMesaj", msg);
        return "error/hata";
    }

    @ExceptionHandler({UnauthorizedAccessException.class, AccessDeniedException.class})
    public Object handleUnauthorized(Exception ex, HttpServletRequest req, Model model) {
        String msg = ex instanceof UnauthorizedAccessException
                ? ex.getMessage()
                : "Bu sayfaya veya işleme erişim yetkiniz bulunmamaktadır.";
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("basarili", false, "mesaj", msg));
        }
        model.addAttribute("hataBaslik", "Erişim Yetkiniz Yok");
        model.addAttribute("hataMesaj", msg);
        return "error/yetkisiz";
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> alanHatalari = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(err -> alanHatalari.putIfAbsent(err.getField(), err.getDefaultMessage()));
        String ilkMesaj = alanHatalari.values().stream().findFirst()
                .orElse("Lütfen form alanlarını eksiksiz ve doğru formatta doldurunuz.");
        if (isApiRequest(req)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("basarili", false, "mesaj", ilkMesaj, "alanHatalari", alanHatalari));
        }
        return ResponseEntity.badRequest().body(Map.of("basarili", false, "mesaj", ilkMesaj));
    }

    @ExceptionHandler(DataAccessException.class)
    public Object handleDatabase(DataAccessException ex, HttpServletRequest req, Model model) {
        log.warn("Veri erişim hatası yakalandı: {}", ex.getMostSpecificCause().getMessage());
        BusinessException translated = errorTranslator.translate(ex);
        return handleBusiness(translated, req, model);
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest req, Model model) {
        log.error("Beklenmeyen uygulama hatası", ex);
        String msg = "İşlem sırasında beklenmeyen bir sorun oluştu. Lütfen tekrar deneyiniz.";
        if (isApiRequest(req)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("basarili", false, "mesaj", msg));
        }
        model.addAttribute("hataBaslik", "Bir Sorun Oluştu");
        model.addAttribute("hataMesaj", msg);
        return "error/hata";
    }
}
