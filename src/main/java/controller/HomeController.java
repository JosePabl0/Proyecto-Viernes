package com.inksticker.controller;

import com.inksticker.entity.Banner;
import com.inksticker.entity.ConfiguracionEstudio;
import com.inksticker.repository.BannerRepository;
import com.inksticker.repository.ConfiguracionEstudioRepository;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final BannerRepository bannerRepository;
    private final ConfiguracionEstudioRepository configuracionEstudioRepository;

    public HomeController(
            BannerRepository bannerRepository,
            ConfiguracionEstudioRepository configuracionEstudioRepository) {
        this.bannerRepository = bannerRepository;
        this.configuracionEstudioRepository = configuracionEstudioRepository;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<Banner> bannersActivos = bannerRepository.findAllByOrderByOrdenAscIdAsc().stream()
                .filter(Banner::isActivo)
                .toList();

        List<Banner> bannersHero = bannersActivos.stream()
                .filter(b -> "HERO".equalsIgnoreCase(b.getTipo()))
                .toList();

        List<Banner> bannersPromo = bannersActivos.stream()
                .filter(b -> "PROMO".equalsIgnoreCase(b.getTipo()))
                .toList();

        List<Banner> bannersSeccion = bannersActivos.stream()
                .filter(b -> "SECCION".equalsIgnoreCase(b.getTipo()))
                .toList();

        ConfiguracionEstudio configEstudio = configuracionEstudioRepository.findById(1L).orElseGet(() -> {
            ConfiguracionEstudio cfg = new ConfiguracionEstudio();
            cfg.setId(1L);
            cfg.setNombreEstudio("InkSticker Studio");
            cfg.setWhatsapp("50688888888");
            return cfg;
        });

        model.addAttribute("bannersActivos", bannersActivos);
        model.addAttribute("bannersHero", bannersHero);
        model.addAttribute("bannersPromo", bannersPromo);
        model.addAttribute("bannersSeccion", bannersSeccion);
        model.addAttribute("configEstudio", configEstudio);

        return "home/index";
    }
}