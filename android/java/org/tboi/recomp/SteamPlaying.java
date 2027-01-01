/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.IOException;
import java.security.SecureRandom;

/** Tells Steam that the game is being played, for as long as it is in front, so that the time counts on the player's account
 *  (R-08). Steam counts it while a connection says so: this one is kept open during the game, beside the native side's, which
 *  opens and closes one to send achievements. If the account is playing on another device, that one is left alone.
 *  No android.* import: android/test/SteamPlayingTest.java runs it against a Steam of its own. */
final class SteamPlaying {
    /** A connection to Steam. receive() waits, and gives null when it has ended. */
    interface Line { void send(byte[] message) throws IOException; byte[] receive() throws IOException; void beat() throws IOException; void close(); }
    interface Dial { Line open() throws IOException; }
    /** name: the account's profile name, each time that Steam says it. It is not for the log. */
    interface Log { void say(String what); default void name(String name) { } }

    /** How long a connection stays with the game not in front. After that, coming back opens another: this one may be dead with nobody told. */
    static final long IDLE = 30_000;
    private static final int OK = 1, INVALID_PASSWORD = 5, ELSEWHERE = 6, ACCESS_DENIED = 15, EXPIRED = 27, REPLACED = 34;

    private final Dial dial;
    private final Log log;
    private final String token, device;
    private final long account, retry, idle;
    private final int app, process;

    private boolean want, told, running, over;       // over: Steam will not have it, asking again would change nothing
    private boolean ended, blocked, stale;           // of the connection now open. blocked: the account plays elsewhere
    private long since;                              // when the game left the front
    private Line open;                               // the connection now open: one that ends late says nothing about the next
    private long signed;                             // when the connection now open was signed in, 0 before that
    private String why;                              // how it ended

    SteamPlaying(Dial dial, Log log, int app, long account, String token, String device, int process, long retry, long idle) {
        this.dial = dial; this.log = log; this.app = app; this.account = account; this.token = token; this.device = device; this.process = process; this.retry = retry; this.idle = idle;
    }

    /** From the screen's thread: it does not wait for the network. */
    synchronized void playing(boolean on) {
        if (want && !on) since = System.currentTimeMillis();
        if (!want && on && System.currentTimeMillis() - since > idle) stale = true;
        want = on;
        if (on && !running && !over) {
            running = true;
            Thread t = new Thread(this::work, "steam-playing");
            t.setDaemon(true);
            t.start();
        }
        notifyAll();
    }

    private void work() {
        int fails = 0;
        while (true) {
            synchronized (this) { if (!want || over) { running = false; return; } }
            long rest = 0;
            synchronized (this) { signed = 0; why = null; open = null; }
            try { if (talk()) fails = 0; }
            catch (IOException | RuntimeException e) {
                synchronized (this) {
                    long held = signed == 0 ? 0 : System.currentTimeMillis() - signed;
                    log.say(why == null ? "no connection: " + e.getClass().getSimpleName() : "lost after " + held / 1000 + " s: " + why);
                    if (held > retry << fails) fails = 0;               // it was a good one: a long game does not wait longer each time
                }
                rest = retry << fails;
                if (fails < 5) fails++;
            }
            synchronized (this) {
                long until = System.currentTimeMillis() + rest, left;
                while (want && !over && (left = until - System.currentTimeMillis()) > 0) pause(left);
            }
        }
    }
    private void pause(long ms) { try { wait(ms); } catch (InterruptedException e) { over = true; } }

    /** One connection, from beginning to end. True when it was ended from here. */
    private boolean talk() throws IOException {
        Line line = dial.open();
        try {
            line.send(SteamWire.frame(SteamWire.HELLO, SteamWire.header(account, 0), SteamWire.hello()));
            byte[] machine = new byte[60];
            SecureRandom random = new SecureRandom();
            random.nextBytes(machine);
            // the same number each time: a connection that died without a word gives way to the next one
            int login = ("playing " + device).hashCode() | 1;
            line.send(SteamWire.frame(SteamWire.LOGON, SteamWire.header(account, 0), SteamWire.logon(account, token, device, login, machine, random.nextLong() >>> 1)));
            SteamWire.Message in = answer(line);
            int result = (int) SteamWire.number(in.body, 1, 2);
            if (result != OK) {
                log.say("signing in: " + result);
                if (result == INVALID_PASSWORD || result == ACCESS_DENIED || result == EXPIRED) synchronized (this) { over = true; return true; }
                throw new IOException("refused");
            }
            byte[] header = SteamWire.header(account, SteamWire.number(in.header, 2, 0));
            long beat = Math.max(1, SteamWire.number(in.body, 3, 9)) * 1000;
            synchronized (this) { ended = blocked = told = stale = false; signed = System.currentTimeMillis(); open = line; }
            Thread t = new Thread(() -> listen(line), "steam-listening");
            t.setDaemon(true);
            t.start();
            try { return keep(line, header, beat); }
            catch (IOException | RuntimeException e) {
                // before the line is closed here, which its listener would take for Steam's doing
                synchronized (this) { if (!ended) { why = "sending: " + e.getClass().getSimpleName(); open = null; } }
                throw e;
            }
        } finally { line.close(); }
    }

    private SteamWire.Message answer(Line line) throws IOException {
        for (byte[] b; (b = line.receive()) != null; ) {
            SteamWire.Message found = null;
            // the profile's name can come in the same bundle, before or after
            for (SteamWire.Message m : SteamWire.split(b)) if (m.kind == SteamWire.LOGON_ANSWER) found = m; else if (m.kind == SteamWire.ACCOUNT_INFO) named(m);
            if (found != null) return found;
        }
        throw new IOException("no answer");
    }

    private boolean keep(Line line, byte[] header, long beat) throws IOException {
        long next = System.currentTimeMillis() + beat;
        while (true) {
            boolean say, on, beats, bye;
            synchronized (this) {
                long now, left;
                while (true) {
                    now = System.currentTimeMillis();
                    if (over) return true;
                    if (ended) throw new IOException("ended");
                    bye = stale || !want && !told && now - since > idle;
                    on = want && !blocked;
                    left = next - now;
                    if (on != told || bye || left <= 0) break;
                    if (!want) left = Math.min(left, since + idle + 1 - now);
                    pause(left);
                }
                say = on != told && !bye; beats = now >= next;
            }
            // outside the lock: playing() never waits for the network
            if (bye) { line.send(SteamWire.frame(SteamWire.LOG_OFF, header, new byte[0])); return true; }
            if (say) {
                line.send(SteamWire.frame(SteamWire.GAMES_PLAYED, header, SteamWire.played(on ? app : 0, account, process)));
                synchronized (this) { told = on; }
                log.say(on ? "playing" : "not playing");
            }
            if (beats) { line.send(SteamWire.frame(SteamWire.HEARTBEAT, header, new byte[0])); line.beat(); next = System.currentTimeMillis() + beat; }
        }
    }

    private void listen(Line line) {
        String how = "closed by Steam";
        try {
            for (byte[] b; (b = line.receive()) != null; ) for (SteamWire.Message m : SteamWire.split(b)) if (m.kind == SteamWire.ACCOUNT_INFO) named(m); else heard(m);
        } catch (IOException | RuntimeException e) { how = e.getClass().getSimpleName(); }
        synchronized (this) { if (open == line) { ended = true; why = how; notifyAll(); } }
    }

    /** The account's profile name. It is not written in the log. One that cannot be read does not stop the time from counting. */
    private void named(SteamWire.Message m) {
        String name = null;
        try {
            Object b = SteamWire.field(m.body, 1);
            if (b instanceof byte[]) name = SteamName.line(new String((byte[]) b, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException unreadable) { }
        log.say(name != null ? "Steam: the profile's name is here" : "Steam: no profile name");
        if (name != null) log.name(name);
    }

    private synchronized void heard(SteamWire.Message m) throws IOException {
        if (m.kind == SteamWire.PLAYING_STATE) {
            blocked = SteamWire.number(m.body, 2, 0) != 0;
            log.say(blocked ? "Steam: the account is playing on another device" : "Steam: playing " + SteamWire.number(m.body, 3, 0));
            notifyAll();                                 // taken elsewhere: nothing is said to be played here until it is free
        } else if (m.kind == SteamWire.LOGGED_OFF) {
            long why = SteamWire.number(m.body, 1, 2);
            log.say("Steam signed out: " + why);
            if (why == ELSEWHERE || why == REPLACED) over = true;            // no fight over the account
            notifyAll();
        }
    }
}
