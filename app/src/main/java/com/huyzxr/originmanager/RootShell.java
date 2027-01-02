package com.huyzxr.originmanager;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

/** Một phiên "su" dùng chung (thread-safe) cho cả MainActivity và HudService. Chỉ gọi từ luồng nền. */
public final class RootShell {
    private static final String END = "__OM_END__";
    private static final RootShell SHARED = new RootShell();

    private Process proc;
    private BufferedWriter in;
    private BufferedReader out;

    static RootShell shared() {
        return SHARED;
    }

    synchronized boolean open() {
        if (alive()) return true;
        try {
            proc = new ProcessBuilder("su").redirectErrorStream(true).start();
            in = new BufferedWriter(new OutputStreamWriter(proc.getOutputStream()));
            out = new BufferedReader(new InputStreamReader(proc.getInputStream()));
            String id = run("id -u");
            if (id != null && id.trim().equals("0")) return true;
        } catch (IOException ignored) {
        }
        close();
        return false;
    }

    synchronized boolean isAlive() {
        return alive();
    }

    private boolean alive() {
        if (proc == null) return false;
        try {
            proc.exitValue();
            return false;
        } catch (IllegalThreadStateException e) {
            return true;
        }
    }

    /** Trả về toàn bộ đầu ra, hoặc null nếu phiên root đã chết. */
    synchronized String run(String cmd) {
        if (proc == null) return null;
        try {
            in.write(cmd);
            in.write("\necho " + END + "\n");
            in.flush();
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = out.readLine()) != null) {
                int i = line.indexOf(END);
                if (i >= 0) {
                    if (i > 0) sb.append(line, 0, i).append('\n');
                    return sb.toString();
                }
                sb.append(line).append('\n');
            }
        } catch (IOException ignored) {
        }
        close();
        return null;
    }

    synchronized void close() {
        if (proc != null) {
            try { in.write("exit\n"); in.flush(); } catch (IOException ignored) { }
            proc.destroy();
        }
        proc = null;
        in = null;
        out = null;
    }
}
