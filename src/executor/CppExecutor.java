package executor;

import util.FileUtils;
import java.io.*;
import java.util.concurrent.TimeUnit;

public class CppExecutor implements CodeExecutor {

    @Override
    public String compile(String sourceCode, String workDir) {
        try {

            File dir = new File(workDir);
            if (!dir.exists()) dir.mkdirs();


            String cppFile = workDir + "/main.cpp";
            FileUtils.writeStringToFile(cppFile, sourceCode);


            ProcessBuilder pb = new ProcessBuilder("g++", "-O2", "main.cpp", "-o", "main");
            pb.directory(dir);
            Process process = pb.start();


            boolean finished = process.waitFor(10, TimeUnit.SECONDS);

            if (!finished) {
                process.destroyForcibly();
                return "Compilation Time Out";
            }


            if (process.exitValue() != 0) {
                return readStream(process.getErrorStream());
            }

            return "";

        } catch (Exception e) {
            return "Compile System Error: " + e.getMessage();
        }
    }

    @Override
    public ExecutionResult run(String workDir, String inputData, int timeLimitMs) {
        try {

            ProcessBuilder pb = new ProcessBuilder("./main");
            pb.directory(new File(workDir));

            long startTime = System.currentTimeMillis();
            Process process = pb.start();


            if (inputData != null && !inputData.isEmpty()) {
                try (OutputStream os = process.getOutputStream();
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os))) {
                    writer.write(inputData);
                    writer.flush();
                }
            }


            boolean finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
            long timeUsed = System.currentTimeMillis() - startTime;

            if (!finished) {
                process.destroyForcibly();
                return new ExecutionResult("TLE", "", "Time Limit Exceeded", timeUsed);
            }


            if (process.exitValue() != 0) {
                String err = readStream(process.getErrorStream());
                return new ExecutionResult("RE", "", "Runtime Error: " + err, timeUsed);
            }


            String output = readStream(process.getInputStream());
            return new ExecutionResult("OK", output.trim(), "", timeUsed);

        } catch (Exception e) {
            return new ExecutionResult("SE", "", "System Error: " + e.getMessage(), 0);
        }
    }


    private String readStream(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }
}