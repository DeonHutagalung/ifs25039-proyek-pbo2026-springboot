package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

/**
 * Menyesuaikan atribut aksesibilitas HTML global Vaadin agar indikator koneksi berada
 * dalam landmark ARIA yang valid dan bahasa dokumen sesuai konten aplikasi.
 */
@Component
public class AccessibilityServiceInitListener implements VaadinServiceInitListener {

    private static final String LANDMARK_FIX_SCRIPT =
            "<script>(function(){"
                    + "var fix=function(){"
                    + "document.querySelectorAll('vaadin-connection-indicator').forEach(function(el){"
                    + "if(!el.hasAttribute('role')){el.setAttribute('role','region');"
                    + "el.setAttribute('aria-label','Status koneksi');}"
                    + "});"
                    + "if(!document.title||!document.title.trim()){document.title='Jam Saya';}"
                    + "};"
                    + "if(document.readyState==='loading'){document.addEventListener('DOMContentLoaded',fix);}"
                    + "else{fix();}"
                    + "new MutationObserver(fix).observe(document.documentElement,{childList:true,subtree:true});"
                    + "})();</script>";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            Document doc = response.getDocument();
            if (doc != null) {
                doc.getElementsByTag("html").attr("lang", "id");
                doc.head().append(LANDMARK_FIX_SCRIPT);
            }
        });
    }
}
