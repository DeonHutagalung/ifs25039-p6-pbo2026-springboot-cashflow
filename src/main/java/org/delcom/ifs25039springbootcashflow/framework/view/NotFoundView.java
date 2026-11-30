package org.delcom.ifs25039springbootcashflow.framework.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import jakarta.servlet.http.HttpServletResponse;

/** Halaman 404: punya judul, landmark main, dan heading level satu (aksesibilitas). */
@PageTitle("Halaman Tidak Ditemukan | Cashflow")
public class NotFoundView extends VerticalLayout implements HasErrorParameter<NotFoundException> {

    public NotFoundView() {
        getElement().setAttribute("role", "main");
        add(new H1("Halaman tidak ditemukan"),
                new Paragraph("Alamat yang Anda buka tidak tersedia di aplikasi Cashflow."),
                new RouterLink("Kembali ke beranda", FinanceView.class));
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
