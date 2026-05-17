package executor;

public class ExecutorFactory {


    public static CodeExecutor getExecutor(String language) {
        if (language == null) {
            throw new IllegalArgumentException("Ngôn ngữ không được để trống");
        }

        switch (language.toUpperCase()) {
            case "CPP":
            case "C++":
                return new CppExecutor();
             case "JAVA":
                 return new JavaExecutor();
             case "PYTHON":
                 return new PythonExecutor();

            default:
                throw new IllegalArgumentException("Hệ thống chưa hỗ trợ ngôn ngữ: " + language);
        }
    }
}