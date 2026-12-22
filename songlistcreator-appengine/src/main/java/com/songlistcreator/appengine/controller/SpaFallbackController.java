package com.songlistcreator.appengine.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaFallbackController {

    // Match GET SPA routes that do not start with /api and do not contain a file extension (.js, .css, .ico, etc.)
    @GetMapping(value = {
            "/{p1:(?!api$)[^\\.]*}",
            "/{p1:(?!api$)[^\\.]*}/{p2:[^\\.]*}",
            "/{p1:(?!api$)[^\\.]*}/{p2:[^\\.]*}/{p3:[^\\.]*}",
            "/{p1:(?!api$)[^\\.]*}/{p2:[^\\.]*}/{p3:[^\\.]*}/{p4:[^\\.]*}"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
