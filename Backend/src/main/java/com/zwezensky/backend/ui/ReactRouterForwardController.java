package com.zwezensky.backend.ui;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the React app for its page URLs, such as /results. Those pages exist only in React Router,
 * so a refresh or bookmark would otherwise get a 404 from Spring. Matches single-segment paths without
 * a dot, so files like /assets/index.js and /api paths are unaffected.
 */
@Controller
public class ReactRouterForwardController {

    @GetMapping("/{page:[^.]+}")
    public String forwardToReactApp() {
        return "forward:/index.html";
    }
}
