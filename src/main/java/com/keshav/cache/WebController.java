package com.keshav.cache;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Server-rendered web UI (Thymeleaf) over the same CacheService as the REST API. */
@Controller
public class WebController {
    private final CacheService service;
    public WebController(CacheService service) { this.service = service; }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String lookupKey, Model model) {
        model.addAttribute("keys", service.keys());
        model.addAttribute("stats", service.stats());
        if (lookupKey != null && !lookupKey.isBlank()) {
            var entry = service.get(lookupKey.trim());
            if (entry.isPresent()) model.addAttribute("entry", entry.get());
            else model.addAttribute("error", "Miss: no live entry for key '" + lookupKey.trim() + "'.");
        }
        return "index";
    }

    @PostMapping("/cache")
    public String put(@RequestParam String key, @RequestParam String value,
                      @RequestParam(required = false) Long ttlSeconds, RedirectAttributes flash) {
        try { service.put(key.trim(), value, ttlSeconds); flash.addFlashAttribute("message", "Stored '" + key.trim() + "'."); }
        catch (RuntimeException e) { flash.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/";
    }

    @PostMapping("/cache/{key}/delete")
    public String delete(@PathVariable String key, RedirectAttributes flash) {
        flash.addFlashAttribute("message", service.delete(key) ? "Deleted '" + key + "'." : "Key '" + key + "' was not present.");
        return "redirect:/";
    }

    @PostMapping("/cache/clear")
    public String clear(RedirectAttributes flash) {
        service.clear(); flash.addFlashAttribute("message", "Cache cleared.");
        return "redirect:/";
    }
}
