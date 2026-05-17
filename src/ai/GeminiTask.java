package ai;

import javax.swing.SwingUtilities;

public class GeminiTask implements Runnable {
    private final String prompt;
    private final GeminiCallback callback;

    public interface GeminiCallback {
        void onSuccess(String rawJsonResult);
        void onError(String errorMessage);
    }

    public GeminiTask(String prompt, GeminiCallback callback) {
        this.prompt = prompt;
        this.callback = callback;
    }

    @Override
    public void run() {
        try {
            String result = GeminiClient.sendPrompt(prompt);

            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    callback.onSuccess(result);
                }
            });

        } catch (Exception e) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    callback.onError(e.getMessage());
                }
            });
        }
    }
}