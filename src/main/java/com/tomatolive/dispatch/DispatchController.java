package com.tomatolive.dispatch;

import com.tomatolive.dispatch.DispatchDtos.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/dispatch")
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @PostMapping("/orders/{orderId}/trigger")
    @PreAuthorize("hasAnyRole('RESTAURANT','ADMIN')")
    public DispatchResultResponse trigger(@PathVariable UUID orderId) {
        return dispatchService.dispatchOrder(orderId);
    }

    @GetMapping("/orders/{orderId}/offers")
    public OfferListResponse listOffers(@PathVariable UUID orderId) {
        return dispatchService.listOffersForOrder(orderId);
    }

    @PostMapping("/offers/{offerId}/accept")
    @PreAuthorize("hasAnyRole('RIDER','ADMIN')")
    public OfferResponse accept(@PathVariable UUID offerId, Authentication auth) {
        UUID riderId = UUID.fromString(auth.getName());
        return dispatchService.acceptOffer(offerId, riderId, hasRole(auth, "ROLE_ADMIN"));
    }

    @PostMapping("/offers/{offerId}/decline")
    @PreAuthorize("hasAnyRole('RIDER','ADMIN')")
    public DispatchResultResponse decline(@PathVariable UUID offerId, Authentication auth) {
        UUID riderId = UUID.fromString(auth.getName());
        return dispatchService.declineOffer(offerId, riderId, hasRole(auth, "ROLE_ADMIN"));
    }

    @PostMapping("/sweep-expired")
    @PreAuthorize("hasRole('ADMIN')")
    public SweepResponse sweepExpired() {
        return dispatchService.sweepExpiredOffers();
    }

    private boolean hasRole(Authentication auth, String role) {
        if (auth == null) return false;
        for (GrantedAuthority ga : auth.getAuthorities()) {
            if (role.equals(ga.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}