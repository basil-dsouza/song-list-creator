package com.songlistcreator.appengine.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class SpaFallbackController {

    // Match any path that does not start with /api and does not contain a file extension (.js, .css, .ico, etc)
    @RequestMapping(value = {
            "/{path:[^\\.]*}",
            "/*/{path:[^\\.]*}",
            "/*/*/{path:[^\\.]*}"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
