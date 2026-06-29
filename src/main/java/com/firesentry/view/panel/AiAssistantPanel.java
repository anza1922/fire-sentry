package com.firesentry.view.panel;

import com.firesentry.config.AppContext;
import com.firesentry.service.AiAssistantService;
import com.firesentry.view.theme.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Panel AI Chatbot — ARIA (Analytic Risk Intelligence Assistant).
 *
 * Fitur:
 * - Tampilan bubble chat modern (user kanan / AI kiri)
 * - Animasi "typing..." saat menunggu respons
 * - Quick prompt buttons untuk pertanyaan umum
 * - Tombol "Sesi Baru" untuk hapus riwayat
 * - Kirim dengan Enter, newline dengan Shift+Enter
 * - Semua network call dilakukan via SwingWorker agar UI tidak freeze
 */
public class AiAssistantPanel extends JPanel {

    // ── Warna khusus panel AI ──────────────────────────────────────────────
    private static final Color AI_BUBBLE_BG   = new Color(242, 244, 255);
    private static final Color AI_BUBBLE_BORDER = new Color(200, 210, 250);
    private static final Color USER_BUBBLE_BG  = new Color(183, 28, 28);
    private static final Color USER_BUBBLE_FG  = Color.WHITE;
    private static final Color ACCENT_AI       = new Color(79, 70, 229);   // indigo
    private static final Color CHAT_BG         = new Color(248, 249, 252);
    private static final Color INPUT_BG        = Color.WHITE;
    private static final Color TYPING_DOT      = new Color(150, 160, 200);

    private static final Font BUBBLE_FONT  = new Font(UITheme.getUiFontName(), Font.PLAIN, 13);
    private static final Font TIME_FONT    = new Font(UITheme.getUiFontName(), Font.PLAIN, 10);
    private static final Font SENDER_FONT  = new Font(UITheme.getUiFontName(), Font.BOLD, 11);
    private static final Font PROMPT_FONT  = new Font(UITheme.getUiFontName(), Font.PLAIN, 12);

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // ── Komponen UI ────────────────────────────────────────────────────────
    private final JPanel chatPanel;
    private final JScrollPane chatScroll;
    private final JTextArea inputArea;
    private final JButton sendButton;
    private final JLabel statusLabel;
    private JPanel typingBubble;

    private boolean isSending = false;

    // ── Quick prompts ──────────────────────────────────────────────────────
    private static final String[] QUICK_PROMPTS = {
        "📊 Ringkasan laporan hari ini",
        "🔥 Lokasi paling rawan kebakaran",
        "⚠️ Laporan kritis yang belum ditangani",
        "📈 Analisis tren kebakaran bulan ini",
        "💡 Rekomendasi pencegahan kebakaran",
        "🗂️ Penyebab kebakaran yang paling sering"
    };

    public AiAssistantPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        // Header
        add(buildHeader(), BorderLayout.NORTH);

        // Chat area
        chatPanel = new JPanel();
        chatPanel.setLayout(new BoxLayout(chatPanel, BoxLayout.Y_AXIS));
        chatPanel.setBackground(CHAT_BG);
        chatPanel.setBorder(new EmptyBorder(16, 12, 16, 12));

        chatScroll = new JScrollPane(chatPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        chatScroll.setBorder(new javax.swing.border.LineBorder(UITheme.BORDER, 1, true));
        chatScroll.getViewport().setBackground(CHAT_BG);
        chatScroll.getVerticalScrollBar().setUnitIncrement(16);

        // Input area
        inputArea = new JTextArea(3, 1);
        inputArea.setFont(BUBBLE_FONT);
        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);
        inputArea.setBackground(INPUT_BG);
        inputArea.setForeground(UITheme.TEXT_PRIMARY);
        inputArea.setBorder(new EmptyBorder(10, 12, 10, 12));
        inputArea.setCaretColor(ACCENT_AI);
        // Enter kirim, Shift+Enter newline
        inputArea.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isShiftDown()) {
                    e.consume();
                    handleSend();
                }
            }
        });

        sendButton = buildSendButton();
        statusLabel = new JLabel("ARIA siap membantu Anda");
        statusLabel.setFont(TIME_FONT);
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        JPanel inputPanel = buildInputPanel();

        // Quick prompts
        JPanel quickPanel = buildQuickPromptsPanel();

        // Center = quick prompts + chat
        JPanel centerWrapper = new JPanel(new BorderLayout(0, 8));
        centerWrapper.setOpaque(false);
        centerWrapper.add(quickPanel, BorderLayout.NORTH);
        centerWrapper.add(chatScroll, BorderLayout.CENTER);

        add(centerWrapper, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        // Tampilkan pesan sambutan
        if (AppContext.getAiAssistant().isConfigured()) {
            showWelcomeMessage();
        } else {
            showApiKeyWarning();
        }
    }

    // ── Build UI components ────────────────────────────────────────────────

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        // Left: icon + title
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);

        // AI Icon badge
        JLabel iconLabel = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Gradient circle
                GradientPaint gp = new GradientPaint(0, 0, ACCENT_AI, getWidth(), getHeight(),
                        new Color(139, 92, 246));
                g2.setPaint(gp);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                // "AI" text
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth("AI")) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString("AI", tx, ty);
                // Online dot
                g2.setColor(new Color(34, 197, 94));
                g2.fillOval(getWidth() - 10, getHeight() - 10, 9, 9);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(getWidth() - 10, getHeight() - 10, 9, 9);
                g2.dispose();
            }
        };
        iconLabel.setPreferredSize(new Dimension(42, 42));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);
        JLabel titleLbl = new JLabel("ARIA — AI Assistant");
        titleLbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 16));
        titleLbl.setForeground(UITheme.TEXT_PRIMARY);
        JLabel subLbl = new JLabel("Analytic Risk Intelligence Assistant · Powered by Groq & Llama 3");
        subLbl.setFont(TIME_FONT);
        subLbl.setForeground(UITheme.TEXT_SECONDARY);
        titleBox.add(titleLbl);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(subLbl);

        left.add(iconLabel);
        left.add(titleBox);

        // Right: New session button
        JButton newSessionBtn = buildNewSessionButton();
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        right.setOpaque(false);
        right.add(newSessionBtn);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        // Separator
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(header, BorderLayout.CENTER);
        JPanel sep = new JPanel();
        sep.setBackground(UITheme.BORDER);
        sep.setPreferredSize(new Dimension(0, 1));
        wrapper.add(sep, BorderLayout.SOUTH);

        return wrapper;
    }

    private JPanel buildQuickPromptsPanel() {
        JPanel outer = new JPanel(new BorderLayout(0, 8));
        outer.setOpaque(false);
        JLabel lbl = new JLabel("Pertanyaan Cepat:");
        lbl.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 11));
        lbl.setForeground(UITheme.TEXT_SECONDARY);
        outer.add(lbl, BorderLayout.NORTH);

        JPanel grid = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        grid.setOpaque(false);
        for (String prompt : QUICK_PROMPTS) {
            JButton btn = buildQuickPromptButton(prompt);
            grid.add(btn);
        }
        outer.add(grid, BorderLayout.CENTER);
        outer.setBorder(new EmptyBorder(0, 0, 8, 0));
        return outer;
    }

    private JButton buildQuickPromptButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isRollover()
                        ? new Color(230, 232, 255)
                        : new Color(240, 242, 255);
                if (getModel().isPressed()) bg = new Color(210, 215, 255);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(new Color(180, 190, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                g2.setColor(new Color(79, 70, 180));
                g2.setFont(PROMPT_FONT);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        btn.setFont(PROMPT_FONT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        btn.setPreferredSize(new Dimension(
                btn.getFontMetrics(PROMPT_FONT).stringWidth(text) + 28, 30));
        btn.addActionListener(e -> {
            if (!isSending) {
                inputArea.setText(text);
                handleSend();
            }
        });
        return btn;
    }

    private JPanel buildInputPanel() {
        JPanel inputCard = new JPanel(new BorderLayout(8, 0));
        inputCard.setBackground(INPUT_BG);
        inputCard.setBorder(new javax.swing.border.CompoundBorder(
                new javax.swing.border.LineBorder(UITheme.BORDER, 1, true),
                new EmptyBorder(8, 12, 8, 8)));

        JScrollPane inputScroll = new JScrollPane(inputArea,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        inputScroll.setBorder(null);
        inputScroll.setOpaque(false);
        inputScroll.getViewport().setOpaque(false);

        // Placeholder
        inputArea.setText("Tanyakan sesuatu tentang data kebakaran... (Enter untuk kirim, Shift+Enter baris baru)");
        inputArea.setForeground(UITheme.TEXT_SECONDARY);
        inputArea.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (inputArea.getForeground().equals(UITheme.TEXT_SECONDARY)) {
                    inputArea.setText("");
                    inputArea.setForeground(UITheme.TEXT_PRIMARY);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (inputArea.getText().isBlank()) {
                    inputArea.setForeground(UITheme.TEXT_SECONDARY);
                    inputArea.setText("Tanyakan sesuatu tentang data kebakaran... (Enter untuk kirim, Shift+Enter baris baru)");
                }
            }
        });

        inputCard.add(inputScroll, BorderLayout.CENTER);
        inputCard.add(sendButton, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.setBorder(new EmptyBorder(10, 0, 0, 0));

        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.setOpaque(false);
        statusLabel.setBorder(new EmptyBorder(0, 4, 0, 0));
        JLabel hint = new JLabel("Enter = Kirim  |  Shift+Enter = Baris Baru");
        hint.setFont(TIME_FONT);
        hint.setForeground(UITheme.TEXT_SECONDARY);
        statusRow.add(statusLabel, BorderLayout.WEST);
        statusRow.add(hint, BorderLayout.EAST);

        south.add(inputCard, BorderLayout.CENTER);
        south.add(statusRow, BorderLayout.SOUTH);
        return south;
    }

    private JButton buildSendButton() {
        JButton btn = new JButton("Kirim ▶") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isEnabled()
                        ? (getModel().isRollover() ? new Color(99, 90, 255) : ACCENT_AI)
                        : new Color(200, 205, 220);
                if (getModel().isPressed()) bg = new Color(55, 48, 200);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 13));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        btn.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(100, 68));
        btn.addActionListener(e -> handleSend());
        return btn;
    }

    private JButton buildNewSessionButton() {
        JButton btn = new JButton("+ Sesi Baru") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isRollover() ? new Color(240, 242, 255) : UITheme.SURFACE;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(new Color(180, 190, 240));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(ACCENT_AI);
                g2.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                int tx = (getWidth() - fm.stringWidth(getText())) / 2;
                int ty = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), tx, ty);
                g2.dispose();
            }
        };
        btn.setFont(new Font(UITheme.getUiFontName(), Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(110, 34));
        btn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Mulai percakapan baru? Riwayat chat akan dihapus.",
                    "Sesi Baru", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                AppContext.getAiAssistant().clearHistory();
                chatPanel.removeAll();
                chatPanel.revalidate();
                chatPanel.repaint();
                showWelcomeMessage();
                updateStatus("Sesi baru dimulai");
            }
        });
        return btn;
    }

    // ── Chat logic ─────────────────────────────────────────────────────────

    private void handleSend() {
        String text = inputArea.getText().trim();
        if (text.isBlank()
                || text.equals("Tanyakan sesuatu tentang data kebakaran... (Enter untuk kirim, Shift+Enter baris baru)")
                || isSending) {
            return;
        }
        if (!AppContext.getAiAssistant().isConfigured()) {
            showApiKeyWarning();
            return;
        }

        // Tampilkan bubble user
        addBubble(text, true);

        // Reset input
        inputArea.setText("");
        inputArea.setForeground(UITheme.TEXT_PRIMARY);

        // Tampilkan animasi typing
        showTypingIndicator();
        setSending(true);
        updateStatus("ARIA sedang mengetik...");

        // Kirim ke AI di background thread
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                return AppContext.getAiAssistant().chat(text);
            }

            @Override
            protected void done() {
                removeTypingIndicator();
                setSending(false);
                try {
                    String answer = get();
                    addBubble(answer, false);
                    updateStatus("ARIA siap membantu Anda");
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String errMsg = cause != null ? cause.getMessage() : ex.getMessage();
                    addErrorBubble("Gagal mendapat respons: " + errMsg);
                    updateStatus("Error — periksa koneksi & API key");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    addErrorBubble("Permintaan dibatalkan.");
                    updateStatus("ARIA siap membantu Anda");
                }
            }
        };
        worker.execute();
    }

    // ── Bubble builders ────────────────────────────────────────────────────

    private void addBubble(String text, boolean isUser) {
        JPanel row = new JPanel(new FlowLayout(
                isUser ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 4));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bubble = buildBubble(text, isUser);
        row.add(bubble);

        chatPanel.add(row);
        chatPanel.add(Box.createVerticalStrut(4));
        chatPanel.revalidate();
        chatPanel.repaint();
        scrollToBottom();
    }

    private JPanel buildBubble(String text, boolean isUser) {
        // Multi-line via JTextArea (read-only, no border)
        JTextArea textArea = new JTextArea(text);
        textArea.setFont(BUBBLE_FONT);
        textArea.setEditable(false);
        textArea.setOpaque(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setForeground(isUser ? USER_BUBBLE_FG : UITheme.TEXT_PRIMARY);
        textArea.setBorder(null);

        // Constrain bubble width to 65% of chat panel
        int maxWidth = Math.max(300, (int)(chatPanel.getWidth() * 0.65));
        textArea.setSize(maxWidth - 32, Integer.MAX_VALUE);
        Dimension pref = textArea.getPreferredSize();
        textArea.setPreferredSize(new Dimension(Math.min(pref.width + 4, maxWidth - 32), pref.height));

        JLabel senderLbl = new JLabel(isUser
                ? (AppContext.getCurrentUser() != null ? AppContext.getCurrentUser().getFullName() : "Saya")
                : "ARIA");
        senderLbl.setFont(SENDER_FONT);
        senderLbl.setForeground(isUser ? new Color(255, 200, 200) : ACCENT_AI);

        JLabel timeLbl = new JLabel(LocalTime.now().format(TIME_FMT));
        timeLbl.setFont(TIME_FONT);
        timeLbl.setForeground(isUser ? new Color(255, 200, 200) : UITheme.TEXT_SECONDARY);

        JPanel bubble = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isUser ? USER_BUBBLE_BG : AI_BUBBLE_BG;
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                if (!isUser) {
                    g2.setColor(AI_BUBBLE_BORDER);
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                }
                g2.dispose();
            }
        };
        bubble.setLayout(new BorderLayout(0, 4));
        bubble.setOpaque(false);
        bubble.setBorder(new EmptyBorder(10, 14, 8, 14));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.add(senderLbl, BorderLayout.WEST);
        topRow.add(timeLbl, BorderLayout.EAST);

        bubble.add(topRow, BorderLayout.NORTH);
        bubble.add(textArea, BorderLayout.CENTER);

        // Max width constraint
        bubble.setMaximumSize(new Dimension(maxWidth, Integer.MAX_VALUE));
        bubble.setPreferredSize(null);

        return bubble;
    }

    private void addErrorBubble(String message) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel bubble = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 235, 238));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(new Color(220, 150, 150));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
            }
        };
        bubble.setOpaque(false);
        bubble.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel errLbl = new JLabel("<html>⚠ " + escapeHtml(message) + "</html>");
        errLbl.setFont(BUBBLE_FONT);
        errLbl.setForeground(UITheme.DANGER);
        bubble.add(errLbl);
        bubble.setMaximumSize(new Dimension(500, Integer.MAX_VALUE));

        row.add(bubble);
        chatPanel.add(row);
        chatPanel.add(Box.createVerticalStrut(4));
        chatPanel.revalidate();
        chatPanel.repaint();
        scrollToBottom();
    }

    // ── Typing indicator ────────────────────────────────────────────────────

    private void showTypingIndicator() {
        typingBubble = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        typingBubble.setOpaque(false);
        typingBubble.setAlignmentX(Component.LEFT_ALIGNMENT);
        typingBubble.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JPanel dot = new JPanel() {
            private float phase = 0;
            private final Timer anim = new Timer(80, e -> { phase += 0.25f; repaint(); });
            {
                setOpaque(false);
                setPreferredSize(new Dimension(64, 34));
                anim.start();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AI_BUBBLE_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(AI_BUBBLE_BORDER);
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));

                int[] cx = {14, 28, 42};
                for (int i = 0; i < 3; i++) {
                    float alpha = 0.3f + 0.7f * (float)(0.5 + 0.5 * Math.sin(phase - i * 1.0));
                    g2.setColor(new Color(
                            TYPING_DOT.getRed(), TYPING_DOT.getGreen(), TYPING_DOT.getBlue(),
                            Math.min(255, (int)(alpha * 255))));
                    int cy = 14;
                    int dy = (int)(3 * Math.sin(phase - i * 1.0));
                    g2.fillOval(cx[i] - 5, cy - 5 + dy, 10, 10);
                }
                g2.dispose();
            }

            @Override
            public void removeNotify() {
                anim.stop();
                super.removeNotify();
            }
        };

        typingBubble.add(dot);
        chatPanel.add(typingBubble);
        chatPanel.revalidate();
        chatPanel.repaint();
        scrollToBottom();
    }

    private void removeTypingIndicator() {
        if (typingBubble != null) {
            chatPanel.remove(typingBubble);
            typingBubble = null;
            chatPanel.revalidate();
            chatPanel.repaint();
        }
    }

    // ── Welcome & warning ──────────────────────────────────────────────────

    private void showWelcomeMessage() {
        String welcome = """
                Halo! Saya ARIA, asisten AI analitik untuk Fire Sentry. 🔥

                Saya dapat membantu Anda:
                • Menganalisis pola dan tren laporan kebakaran
                • Mengidentifikasi lokasi paling rawan
                • Merangkum laporan kritis yang butuh perhatian
                • Memberikan rekomendasi pencegahan dan penanganan
                • Menjawab pertanyaan tentang data di sistem

                Silakan gunakan tombol pertanyaan cepat di atas, atau ketik \
                pertanyaan Anda sendiri. Saya siap membantu!""";
        addBubble(welcome, false);
    }

    private void showApiKeyWarning() {
        JPanel warning = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 248, 230));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.setColor(new Color(250, 200, 100));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                g2.dispose();
            }
        };
        warning.setOpaque(false);
        warning.setBorder(new EmptyBorder(16, 20, 16, 20));
        warning.setAlignmentX(Component.LEFT_ALIGNMENT);
        warning.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        JLabel icon = new JLabel("🔑");
        icon.setFont(new Font(UITheme.getUiFontName(), Font.PLAIN, 32));
        JLabel msg = new JLabel("<html><b>API Key Belum Dikonfigurasi</b><br><br>"
                + "Untuk menggunakan fitur AI Assistant, tambahkan Groq API key Anda di:<br>"
                + "<b>Pengaturan → AI Assistant → Groq API Key</b><br><br>"
                + "Dapatkan API key gratis (Llama 3) di: <b>console.groq.com</b></html>");
        msg.setFont(BUBBLE_FONT);
        msg.setForeground(new Color(120, 80, 0));

        warning.add(icon, BorderLayout.WEST);
        warning.add(msg, BorderLayout.CENTER);

        chatPanel.add(warning);
        chatPanel.add(Box.createVerticalStrut(8));
        chatPanel.revalidate();
        chatPanel.repaint();
    }

    // ── Utilities ──────────────────────────────────────────────────────────

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = chatScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private void setSending(boolean sending) {
        isSending = sending;
        sendButton.setEnabled(!sending);
        sendButton.setText(sending ? "..." : "Kirim ▶");
        inputArea.setEnabled(!sending);
    }

    private void updateStatus(String text) {
        statusLabel.setText(text);
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
