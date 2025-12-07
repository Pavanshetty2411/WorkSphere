package com.example.WorkSphere.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RootController {

    /**
     * Redirects requests to the root URL ("/") of the backend
     * to the frontend application's URL.
     */
    @GetMapping("/")
    public String redirectToFrontend() {
        return "redirect:http://localhost:3000";
    }
}