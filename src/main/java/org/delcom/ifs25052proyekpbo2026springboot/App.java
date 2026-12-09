package org.delcom.ifs25052proyekpbo2026springboot;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@Push
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PageTitle("PilahPintar - Klasifikasi Sampah Berbasis AI")
@Meta(name = "description", content = "Aplikasi PilahPintar untuk mengenali jenis sampah dan panduan pemilahan yang benar.")
@Meta(name = "theme-color", content = "#0F766E")
public class App implements AppShellConfigurator {

    public static void main(String[] args) {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }
}
