package com.pavani.supportangent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EvalController {

    private final EvalRunner runner;

    public EvalController(EvalRunner runner) {
        this.runner = runner;
    }

    @GetMapping("/eval/run")
    public String run() {
        return runner.start();
    }

    @GetMapping("/eval/report")
    public String report() {
        return runner.report();
    }
}
