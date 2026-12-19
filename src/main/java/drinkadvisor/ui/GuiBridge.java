package drinkadvisor.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class GuiBridge {

    private static final String CHECK_BOX = "CHECK_BOX";
    private static final String QUESTION_CARD = "question";
    private static final String RESULT_CARD = "result";

    private Map<String, String> texts;
    private final Set<String> shownResults = new HashSet<>();
    private final List<AbstractButton> optionButtons = new ArrayList<>();

    private JFrame frame;
    private CardLayout cards;
    private JPanel cardPanel;
    private JPanel optionsPanel;
    private JLabel questionLabel;
    private JLabel hintLabel;
    private JButton nextButton;
    private JButton restartButton;
    private JButton exitButton;
    private JTextArea historyArea;
    private JTextArea resultArea;

    public void setTexts(Map<String, String> texts) {
        if (frame == null) {
            this.texts = texts;
            try {
                SwingUtilities.invokeAndWait(this::buildFrame);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    }

    public List<Object> ask(String question, String selectionType, List<String> labels,
                            List<Object> values, Object defaultValue) {
        CompletableFuture<List<Object>> answer = new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> showQuestion(question, selectionType, labels, values, defaultValue, answer));
        return await(answer);
    }

    public void showResult(String title, String description) {
        SwingUtilities.invokeLater(() -> {
            if (shownResults.add(title)) {
                resultArea.append(title + "\n" + description + "\n\n");
            }
        });
    }

    public boolean finish() {
        CompletableFuture<Boolean> decision = new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> {
            replaceListeners(restartButton, e -> decision.complete(true));
            replaceListeners(exitButton, e -> decision.complete(false));
            cards.show(cardPanel, RESULT_CARD);
        });
        return await(decision);
    }

    public void reset() {
        SwingUtilities.invokeLater(() -> {
            if (frame == null) {
                return;
            }
            historyArea.setText("");
            resultArea.setText("");
            shownResults.clear();
            cards.show(cardPanel, QUESTION_CARD);
        });
    }

    public void close() {
        SwingUtilities.invokeLater(() -> {
            if (frame != null) {
                frame.dispose();
            }
        });
    }

    private void buildFrame() {
        frame = new JFrame(texts.get("APP_TITLE"));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel header = new JLabel(texts.get("HEADER_SUBTITLE"));
        header.setFont(header.getFont().deriveFont(Font.BOLD, 14f));
        header.setBorder(new EmptyBorder(10, 12, 10, 12));

        historyArea = new JTextArea();
        historyArea.setEditable(false);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        JScrollPane historyScroll = new JScrollPane(historyArea);
        historyScroll.setBorder(BorderFactory.createTitledBorder(texts.get("HISTORY_TITLE")));
        historyScroll.setPreferredSize(new Dimension(290, 400));

        cards = new CardLayout();
        cardPanel = new JPanel(cards);
        cardPanel.add(buildQuestionCard(), QUESTION_CARD);
        cardPanel.add(buildResultCard(), RESULT_CARD);

        frame.add(header, BorderLayout.NORTH);
        frame.add(historyScroll, BorderLayout.WEST);
        frame.add(cardPanel, BorderLayout.CENTER);
        frame.setSize(900, 500);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel buildQuestionCard() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        questionLabel = new JLabel();
        questionLabel.setFont(questionLabel.getFont().deriveFont(Font.BOLD, 17f));
        questionLabel.setAlignmentX(0f);
        hintLabel = new JLabel();
        hintLabel.setFont(hintLabel.getFont().deriveFont(Font.ITALIC));
        hintLabel.setAlignmentX(0f);
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(questionLabel);
        top.add(Box.createVerticalStrut(6));
        top.add(hintLabel);

        optionsPanel = new JPanel();
        optionsPanel.setLayout(new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));

        nextButton = new JButton(texts.get("BUTTON_NEXT"));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(nextButton);

        panel.add(top, BorderLayout.NORTH);
        panel.add(optionsPanel, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildResultCard() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel(texts.get("RESULT_TITLE"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 17f));

        resultArea = new JTextArea();
        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setFont(resultArea.getFont().deriveFont(15f));

        restartButton = new JButton(texts.get("BUTTON_RESTART"));
        exitButton = new JButton(texts.get("BUTTON_EXIT"));
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(restartButton);
        bottom.add(exitButton);

        panel.add(title, BorderLayout.NORTH);
        panel.add(new JScrollPane(resultArea), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void showQuestion(String question, String selectionType, List<String> labels,
                              List<Object> values, Object defaultValue, CompletableFuture<List<Object>> answer) {
        boolean multiple = CHECK_BOX.equals(selectionType);
        questionLabel.setText("<html><body style='width: 480px'>" + question + "</body></html>");
        hintLabel.setText(texts.get(multiple ? "HINT_MULTI" : "HINT_SINGLE"));

        optionsPanel.removeAll();
        optionButtons.clear();
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < labels.size(); i++) {
            AbstractButton button = multiple ? new JCheckBox(labels.get(i)) : new JRadioButton(labels.get(i));
            button.setAlignmentX(0f);
            button.setFont(button.getFont().deriveFont(15f));
            button.setSelected(defaultValue != null && Objects.equals(values.get(i), defaultValue));
            button.addActionListener(e -> updateNextEnabled());
            if (!multiple) {
                group.add(button);
            }
            optionButtons.add(button);
            optionsPanel.add(button);
            optionsPanel.add(Box.createVerticalStrut(6));
        }
        replaceListeners(nextButton, e -> submit(question, labels, values, answer));
        updateNextEnabled();
        cards.show(cardPanel, QUESTION_CARD);
        optionsPanel.revalidate();
        optionsPanel.repaint();
    }

    private void updateNextEnabled() {
        nextButton.setEnabled(optionButtons.stream().anyMatch(AbstractButton::isSelected));
    }

    private void submit(String question, List<String> labels, List<Object> values,
                        CompletableFuture<List<Object>> answer) {
        List<Object> chosen = new ArrayList<>();
        List<String> chosenLabels = new ArrayList<>();
        for (int i = 0; i < optionButtons.size(); i++) {
            if (optionButtons.get(i).isSelected()) {
                chosen.add(values.get(i));
                chosenLabels.add(labels.get(i));
            }
        }
        historyArea.append(question + "\n   → " + String.join(", ", chosenLabels) + "\n\n");
        nextButton.setEnabled(false);
        answer.complete(chosen);
    }

    private static void replaceListeners(JButton button, ActionListener listener) {
        for (ActionListener old : button.getActionListeners()) {
            button.removeActionListener(old);
        }
        button.addActionListener(listener);
    }

    private static <T> T await(CompletableFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }
}