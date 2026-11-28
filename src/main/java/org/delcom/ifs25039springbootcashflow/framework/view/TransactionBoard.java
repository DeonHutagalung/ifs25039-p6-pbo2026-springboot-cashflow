package org.delcom.ifs25039springbootcashflow.framework.view;

import org.delcom.ifs25039springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25039springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.BalanceSummary;
import org.delcom.ifs25039springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceUseCase;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Papan transaksi milik satu pengguna: kartu ringkasan, toolbar (cari/filter/urut/AI/tambah) dan grid.
 * Dipakai oleh FinanceView (milik sendiri, bisa diubah) dan UserTransactionsView (admin, read-only).
 */
public class TransactionBoard extends VerticalLayout {

    private final int ownerId;
    private final boolean readOnly;
    private final FinanceUseCase finance;
    private final FinanceAiUseCase financeAi;
    private final FinancePresenter presenter;
    private final FileStorage storage;

    private final Grid<Transaction> grid = new Grid<>();
    private final TextField search = new TextField();
    private final ComboBox<TransactionTypeFilter> typeFilter = new ComboBox<>();
    private final ComboBox<SortOption> sortOption = new ComboBox<>();
    private final Span totalValue = new Span("0");
    private final Span incomeValue = new Span();
    private final Span expenseValue = new Span();
    private final Span balanceValue = new Span();

    public TransactionBoard(int ownerId, boolean readOnly, FinanceUseCase finance, FinanceAiUseCase financeAi,
                            FinancePresenter presenter, FileStorage storage) {
        this.ownerId = ownerId;
        this.readOnly = readOnly;
        this.finance = finance;
        this.financeAi = financeAi;
        this.presenter = presenter;
        this.storage = storage;

        setPadding(false);
        setSpacing(true);
        setWidthFull();

        add(buildSummary(), buildToolbar(), buildGrid());
        refresh();
    }

    // ------------------------------------------------------------------ susunan UI

    private HorizontalLayout buildSummary() {
        HorizontalLayout row = new HorizontalLayout(
                PageCard.stat("Total transaksi", totalValue, "#6B7280"),
                PageCard.stat("Pemasukan", incomeValue, "#16A34A"),
                PageCard.stat("Pengeluaran", expenseValue, "#DC2626"),
                PageCard.stat("Saldo", balanceValue, "#2563EB"));
        row.setWidthFull();
        row.setSpacing(true);
        row.getStyle().set("flex-wrap", "wrap");
        return row;
    }

    private HorizontalLayout buildToolbar() {
        search.setPlaceholder("Cari keterangan...");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());

        typeFilter.setLabel("Tipe");
        typeFilter.setItems(TransactionTypeFilter.values());
        typeFilter.setItemLabelGenerator(TransactionTypeFilter::label);
        typeFilter.setValue(TransactionTypeFilter.ALL);
        typeFilter.addValueChangeListener(e -> refresh());

        sortOption.setLabel("Urutan");
        sortOption.setItems(SortOption.values());
        sortOption.setItemLabelGenerator(SortOption::label);
        sortOption.setValue(SortOption.NEWEST_FIRST);
        sortOption.addValueChangeListener(e -> refresh());

        Button reload = new Button("Muat ulang", VaadinIcon.REFRESH.create(), e -> refresh());

        HorizontalLayout bar = new HorizontalLayout(search, typeFilter, sortOption, reload);
        if (!readOnly) {
            Button ai = new Button("Generate AI", VaadinIcon.MAGIC.create(), e -> openAiDialog());
            ai.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
            Button income = new Button("Pemasukan", VaadinIcon.PLUS.create(),
                    e -> openTransactionDialog(TransactionType.INCOME));
            income.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
            Button expense = new Button("Pengeluaran", VaadinIcon.MINUS.create(),
                    e -> openTransactionDialog(TransactionType.EXPENSE));
            expense.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            bar.add(ai, income, expense);
        }
        bar.setWidthFull();
        bar.setAlignItems(FlexComponent.Alignment.END);
        bar.getStyle().set("flex-wrap", "wrap");
        return bar;
    }

    private Grid<Transaction> buildGrid() {
        GridStyles.apply(grid);
        grid.addColumn(Transaction::getId).setHeader("ID").setSortable(true).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Transaction::getDescription).setHeader("Keterangan").setSortable(true).setFlexGrow(1);
        grid.addColumn(t -> presenter.formatMoney(t.getAmount())).setHeader("Jumlah")
                .setComparator(Comparator.comparingLong(Transaction::getAmount)).setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::typeBadge).setHeader("Tipe")
                .setComparator(Comparator.comparing(Transaction::getType)).setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::proofThumbnail).setHeader("Bukti").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(t -> presenter.formatDateTime(t.getCreatedAt())).setHeader("Waktu")
                .setComparator(Comparator.comparing(Transaction::getCreatedAt)).setAutoWidth(true).setFlexGrow(0);
        if (!readOnly) {
            grid.addComponentColumn(this::actions).setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);
        }
        return grid;
    }

    private Span typeBadge(Transaction t) {
        Span badge = new Span(t.getType().label());
        badge.getElement().getThemeList().add("badge");
        badge.getElement().getThemeList().add(t.getType() == TransactionType.INCOME ? "success" : "error");
        return badge;
    }

    private com.vaadin.flow.component.Component proofThumbnail(Transaction t) {
        if (!t.hasProof()) {
            return new Span("-");
        }
        String url = FileStorage.urlOf(t.getProofPath());
        Image image = new Image(url, "Bukti transaksi");
        image.setHeight("40px");
        image.getStyle().set("cursor", "pointer").set("border-radius", "4px").set("object-fit", "cover");
        image.addClickListener(e -> new ImagePreviewDialog(url, "Bukti: " + t.getDescription()).open());
        return image;
    }

    private Button actions(Transaction t) {
        Button delete = new Button(VaadinIcon.TRASH.create(), e -> confirmDelete(t));
        delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_ICON);
        delete.getElement().setAttribute("aria-label", "Hapus");
        delete.getElement().setAttribute("title", "Hapus");
        return delete;
    }

    // ------------------------------------------------------------------ data

    private void refresh() {
        try {
            List<Transaction> list = finance.listTransactions(
                    ownerId, search.getValue(), typeFilter.getValue(), sortOption.getValue());
            grid.setItems(list);
            BalanceSummary summary = finance.getBalance(ownerId);
            totalValue.setText(String.valueOf(summary.count()));
            incomeValue.setText(presenter.formatMoney(summary.income()));
            expenseValue.setText(presenter.formatMoney(summary.expense()));
            balanceValue.setText(presenter.formatMoney(summary.balance()));
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        }
    }

    // ------------------------------------------------------------------ dialog tambah

    private void openTransactionDialog(TransactionType type) {
        Dialog dialog = DialogUi.create("Tambah " + type.label(), type.label());

        TextField description = new TextField("Keterangan");
        description.setWidthFull();
        description.setRequired(true);
        description.setMaxLength(500);
        description.setPlaceholder("mis. Gaji bulanan / Makan siang");

        TextField amount = new TextField("Jumlah");
        amount.setWidthFull();
        amount.setRequired(true);
        amount.setPrefixComponent(new Span("Rp"));
        amount.setAllowedCharPattern("[0-9]");
        amount.setPlaceholder("1000000");

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) FileStorage.MAX_BYTES);
        upload.setDropLabel(new Span("Seret bukti (opsional) ke sini"));
        String[] fileName = new String[1];
        byte[][] fileData = new byte[1][];
        upload.addSucceededListener(e -> {
            try {
                fileData[0] = buffer.getInputStream().readAllBytes();
                fileName[0] = e.getFileName();
            } catch (IOException ex) {
                Notifier.error("Gagal membaca file bukti");
            }
        });
        upload.addFileRejectedListener(e -> Notifier.error(e.getErrorMessage()));
        upload.getElement().addEventListener("file-remove", e -> {
            fileData[0] = null;
            fileName[0] = null;
        });

        ProgressBar bar = DialogUi.progressBar();
        VerticalLayout body = new VerticalLayout(description, amount, new Span("Bukti transaksi (opsional)"),
                upload, bar);
        body.setPadding(false);
        dialog.add(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> Async.run(bar, () -> {
            String stored = fileData[0] == null ? null : storage.store(fileName[0], fileData[0]);
            try {
                return finance.addTransaction(ownerId, description.getValue(), amount.getValue(), type, stored);
            } catch (DomainException ex) {
                storage.delete(stored); // jangan tinggalkan file yatim
                throw ex;
            }
        }, saved -> {
            Notifier.ok(presenter.addedMessage(saved));
            dialog.close();
            refresh();
        }, Notifier::error, save, cancel));
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    // ------------------------------------------------------------------ dialog hapus

    private void confirmDelete(Transaction t) {
        Dialog dialog = DialogUi.create("Konfirmasi Hapus", "Hapus");
        ProgressBar bar = DialogUi.progressBar();
        dialog.add(new VerticalLayout(
                new Span("Hapus transaksi \"" + t.getDescription() + "\" senilai "
                        + presenter.formatMoney(t.getAmount()) + "? Tindakan ini tidak dapat dibatalkan."),
                bar));

        Button cancel = new Button("Batal", e -> dialog.close());
        Button confirm = new Button("Hapus");
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(e -> Async.run(bar, () -> {
            finance.deleteTransaction(ownerId, t.getId());
            if (t.hasProof()) {
                storage.delete(t.getProofPath());
            }
            return t;
        }, deleted -> {
            Notifier.ok(presenter.deletedMessage(deleted));
            dialog.close();
            refresh();
        }, Notifier::error, confirm, cancel));
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    // ------------------------------------------------------------------ dialog AI

    private void openAiDialog() {
        Dialog dialog = DialogUi.create("Generate Transaksi dengan AI", "AI");
        dialog.setWidth("680px");

        TextArea prompt = new TextArea("Catatan keuangan");
        prompt.setWidthFull();
        prompt.setMinHeight("120px");
        prompt.setMaxLength(4000);
        prompt.setPlaceholder("Contoh: Gaji bulan ini 5 juta, beli makan siang 35 ribu, bayar listrik 450 ribu");

        ProgressBar bar = DialogUi.progressBar();

        Grid<AiGeneratedTransaction> preview = new Grid<>();
        preview.addColumn(AiGeneratedTransaction::description).setHeader("Keterangan").setFlexGrow(1);
        preview.addColumn(i -> presenter.formatMoney(i.amount())).setHeader("Jumlah").setAutoWidth(true);
        preview.addColumn(i -> i.type().label()).setHeader("Tipe").setAutoWidth(true);
        preview.setHeight("220px");
        preview.setVisible(false);

        VerticalLayout body = new VerticalLayout(prompt, bar, preview);
        body.setPadding(false);
        dialog.add(body);

        List<AiGeneratedTransaction> generated = new ArrayList<>();
        Button cancel = new Button("Batal", e -> dialog.close());
        Button process = new Button("Proses AI", VaadinIcon.MAGIC.create());
        Button add = new Button("Tambahkan ke Catatan");
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add.setEnabled(false);

        process.addClickListener(e -> {
            add.setEnabled(false);
            Async.run(bar, () -> financeAi.generateTransactions(prompt.getValue()), items -> {
                generated.clear();
                generated.addAll(items);
                preview.setItems(items);
                preview.setVisible(true);
                add.setEnabled(true);
            }, Notifier::error, process);
        });

        add.addClickListener(e -> Async.run(bar,
                () -> financeAi.saveGeneratedTransactions(ownerId, new ArrayList<>(generated)),
                saved -> {
                    Notifier.ok(presenter.aiSavedMessage(saved.size()));
                    dialog.close();
                    refresh();
                }, Notifier::error, add, process, cancel));

        dialog.getFooter().add(cancel, process, add);
        dialog.open();
    }
}
