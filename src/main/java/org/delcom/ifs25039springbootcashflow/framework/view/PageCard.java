package org.delcom.ifs25039springbootcashflow.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/** Kartu konten halaman + varian kartu statistik (kartu ringkasan saldo). */
public class PageCard extends Div {

    public PageCard() {
        addClassName("cf-card");
    }

    public PageCard(String title) {
        this();
        Span heading = new Span(title);
        heading.addClassName("cf-card-title");
        add(heading);
    }

    static PageCard stat(String title, Span value, String accentColor) {
        PageCard card = new PageCard();
        card.addClassName("cf-stat");
        card.getStyle().set("border-left", "4px solid " + accentColor);
        Span label = new Span(title);
        label.addClassName("cf-stat-label");
        value.addClassName("cf-stat-value");
        card.add(label, value);
        return card;
    }
}
