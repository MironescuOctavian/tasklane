package com.octavianmironescu.tasklane.card;

import com.octavianmironescu.tasklane.auth.CurrentUser;
import com.octavianmironescu.tasklane.card.CardDtos.CardResponse;
import com.octavianmironescu.tasklane.card.CardDtos.CreateCardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.MoveCardRequest;
import com.octavianmironescu.tasklane.card.CardDtos.UpdateCardRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CardController {

    private final CardService service;

    public CardController(CardService service) {
        this.service = service;
    }

    @PostMapping("/api/boards/{boardId}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    CardResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID boardId,
                        @Valid @RequestBody CreateCardRequest request) {
        return service.create(boardId, CurrentUser.id(jwt), request);
    }

    @PutMapping("/api/cards/{cardId}")
    CardResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID cardId,
                        @Valid @RequestBody UpdateCardRequest request) {
        return service.update(cardId, CurrentUser.id(jwt), request);
    }

    @PostMapping("/api/cards/{cardId}/move")
    CardResponse move(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID cardId,
                      @Valid @RequestBody MoveCardRequest request) {
        return service.move(cardId, CurrentUser.id(jwt), request);
    }

    @DeleteMapping("/api/cards/{cardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID cardId) {
        service.delete(cardId, CurrentUser.id(jwt));
    }
}
