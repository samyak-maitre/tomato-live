package com.tomatolive.eval;

import com.tomatolive.config.ApiException;
import com.tomatolive.eval.EvalDtos.SeedActorsRequest;
import com.tomatolive.eval.EvalDtos.SeedActorsResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eval")
public class EvalController {

    private final EvalService evalService;
    private final boolean evalEnabled;

    public EvalController(EvalService evalService, @Value("${app.eval.enabled:false}") boolean evalEnabled) {
        this.evalService = evalService;
        this.evalEnabled = evalEnabled;
    }

    @PostMapping("/actors")
    public SeedActorsResponse seedActors(@Valid @RequestBody SeedActorsRequest request) {
        if (!evalEnabled) {
            throw new ApiException(HttpStatus.NOT_FOUND, "EVAL_DISABLED", "Eval endpoints are disabled");
        }
        return evalService.seedActors(request);
    }
}