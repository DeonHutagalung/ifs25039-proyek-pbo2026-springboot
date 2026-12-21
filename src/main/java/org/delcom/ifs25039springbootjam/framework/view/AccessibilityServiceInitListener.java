package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

/**
 * Menyesuaikan atribut aksesibilitas HTML global Vaadin: landmark indikator koneksi,
 * daftar tab ARIA yang valid, judul non-kosong, dan bahasa dokumen.
 */
@Component
public class AccessibilityServiceInitListener implements VaadinServiceInitListener {

    private static final String A11Y_FIX_SCRIPT =
            "<script>(function(){"
                    + "var timer=null;"
                    + "var cleanDiv=function(d){"
                    + "if(d.hasAttribute('tabindex'))d.removeAttribute('tabindex');"
                    + "if(d.getAttribute('role')!=='none')d.setAttribute('role','none');"
                    + "};"
                    + "var fix=function(){"
                    + "document.querySelectorAll('vaadin-connection-indicator').forEach(function(el){"
                    + "if(!el.hasAttribute('role')){el.setAttribute('role','region');"
                    + "el.setAttribute('aria-label','Status koneksi');}"
                    + "});"
                    + "document.querySelectorAll('vaadin-tabs').forEach(function(tabs){"
                    + "tabs.querySelectorAll('div[tabindex]').forEach(cleanDiv);"
                    + "if(tabs.shadowRoot){tabs.shadowRoot.querySelectorAll('div[tabindex]').forEach(cleanDiv);}"
                    + "});"
                    + "if(!document.title||!document.title.trim()){document.title='Jam Saya';}"
                    + "};"
                    + "var schedule=function(){if(timer)clearTimeout(timer);timer=setTimeout(fix,120);};"
                    + "if(document.readyState==='loading'){document.addEventListener('DOMContentLoaded',function(){fix();setTimeout(fix,400);});}"
                    + "else{fix();setTimeout(fix,400);}"
                    + "window.addEventListener('vaadin-router-location-changed',schedule);"
                    + "var startObs=function(){"
                    + "if(!document.body)return;"
                    + "new MutationObserver(schedule).observe(document.body,{childList:true});"
                    + "};"
                    + "if(document.body)startObs();else document.addEventListener('DOMContentLoaded',startObs);"
                    + "})();</script>";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            Document doc = response.getDocument();
            if (doc != null) {
                doc.getElementsByTag("html").attr("lang", "id");
                doc.head().append(A11Y_FIX_SCRIPT);
            }
        });
    }
}
