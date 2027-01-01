/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** R-08: telling Steam that the game is being played, against a Steam made here. No network, no account. */
public final class SteamPlayingTest {
    static final int APP = 250900;
    static final long WHO = 76561197960265728L + 4_000_000_000L;       // an account number above 31 bits, that is nobody's here

    static void yes(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    static void is(Object got, Object want, String what) { if (!want.equals(got)) throw new AssertionError(what + ": <" + got + "> and not <" + want + ">"); }

    /** Steam's end: what was said to it, in short, and what it answers. */
    static final class Fake implements SteamPlaying.Dial {
        final LinkedBlockingQueue<String> said = new LinkedBlockingQueue<>();
        volatile int result = 1, beat = 100, opened;
        volatile boolean down, broken, slow;         // broken: nothing can be sent. slow: a line closed here ends only when told
        volatile End last;
        volatile byte[] name;                         // what comes of the profile, in the same bundle as the answer to signing in
        final class End implements SteamPlaying.Line {
            final LinkedBlockingQueue<byte[]> in = new LinkedBlockingQueue<>();
            public void send(byte[] b) throws IOException {
                if (broken) { broken = false; throw new IOException("broken"); }
                SteamWire.Message m = SteamWire.split(b).get(0);
                is(SteamWire.number(m.header, 1, 0), WHO, "the account");
                switch (m.kind) {
                    case SteamWire.HELLO: break;
                    case SteamWire.LOGON:
                        is(new String((byte[]) SteamWire.field(m.body, 108)), "key", "the key");
                        said.add("in " + SteamWire.number((byte[]) SteamWire.field(m.body, 11), 1, 0));
                        byte[] answer = SteamWire.frame(SteamWire.LOGON_ANSWER, SteamWire.header(WHO, 77), new SteamWire.Out().number(1, result).number(3, beat).done());
                        in.add(name == null ? answer : bundle(answer, SteamWire.frame(SteamWire.ACCOUNT_INFO, SteamWire.header(WHO, 77), name)));
                        break;
                    case SteamWire.GAMES_PLAYED: {
                        is(SteamWire.number(m.header, 2, 0), 77L, "the session");
                        byte[] g = (byte[]) SteamWire.field(m.body, 1);
                        if (g != null) is(SteamWire.number(g, 12, 0), WHO & 0xffffffffL, "the owner");
                        said.add(g == null ? "nothing" : "game " + SteamWire.number(g, 2, 0));
                        break;
                    }
                    case SteamWire.HEARTBEAT: said.add("beat"); break;
                    case SteamWire.LOG_OFF: said.add("out"); break;
                    default: said.add("? " + m.kind);
                }
            }
            public byte[] receive() throws IOException { try { byte[] b = in.take(); return b.length == 0 ? null : b; } catch (InterruptedException e) { throw new IOException(e); } }
            public void beat() { }
            public void close() { if (!slow) end(); }
            void end() { in.add(new byte[0]); }
        }
        public SteamPlaying.Line open() throws IOException { opened++; if (down) throw new IOException("down"); return last = new End(); }
        void hear(int kind, SteamWire.Out body) { last.in.add(SteamWire.frame(kind, SteamWire.header(WHO, 77), body.done())); }
        void next(String want) throws Exception { is(String.valueOf(said.poll(5, TimeUnit.SECONDS)), want, "said to Steam"); }
        void quiet(String when) throws Exception { is(String.valueOf(said.poll(250, TimeUnit.MILLISECONDS)), "null", when); }
    }
    static byte[] bundle(byte[]... all) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] m : all) { for (int i = 0; i < 32; i += 8) o.write(m.length >>> i); o.write(m, 0, m.length); }
        return SteamWire.frame(SteamWire.MULTI, new byte[0], new SteamWire.Out().bytes(2, o.toByteArray()).done());
    }
    static SteamPlaying playing(Fake f) { return playing(f, SteamPlaying.IDLE); }
    static SteamPlaying playing(Fake f, long idle) { return new SteamPlaying(f, s -> { yes(!s.contains("key") && !s.contains("" + WHO), "a secret in the log: " + s); }, APP, WHO, "key", "test", 1234, 20, idle); }

    public static void main(String[] x) throws Exception {
        wire();
        line();
        time();
        System.out.println("SteamPlayingTest: ok");
        System.exit(0);
    }

    static void time() throws Exception {
        Fake f = new Fake();
        SteamPlaying p = playing(f);
        p.playing(false); f.quiet("not in front: nothing is opened"); is(f.opened, 0, "opened");
        p.playing(true); String in = f.said.poll(5, TimeUnit.SECONDS);
        yes(in != null && in.startsWith("in ") && !in.equals("in 0"), "a number of its own: " + in);
        f.next("game 250900"); p.playing(true); f.quiet("said once");
        p.playing(false); f.next("nothing");
        p.playing(true); f.next("game 250900"); is(f.opened, 1, "a short pause keeps the connection");

        // lost: another one, under the same number, and it is said again
        f.last.close(); f.next(in); f.next("game 250900"); is(f.opened, 2, "opened");

        // another device plays: nothing is played here until that ends
        f.hear(SteamWire.PLAYING_STATE, new SteamWire.Out().number(2, 1).number(3, 570)); f.next("nothing"); p.playing(false); p.playing(true); f.quiet("blocked");
        f.hear(SteamWire.PLAYING_STATE, new SteamWire.Out().number(2, 0)); f.next("game 250900");
        f.hear(SteamWire.PLAYING_STATE, new SteamWire.Out().number(2, 0).number(3, APP)); f.quiet("the usual answer");

        // Steam gives the place to another: not taken back
        f.hear(SteamWire.LOGGED_OFF, new SteamWire.Out().number(1, 34)); f.last.close(); f.quiet("replaced");
        p.playing(false); p.playing(true); f.quiet("replaced, and back in front"); is(f.opened, 2, "opened");

        // a long time away: signed out, and another connection on coming back
        Fake away = new Fake(); SteamPlaying a = playing(away, 300); a.playing(true); away.next(in); away.next("game 250900");
        a.playing(false); away.next("nothing"); away.next("out"); away.quiet("away"); is(away.opened, 1, "opened");
        a.playing(true); away.next(in); away.next("game 250900");
        // in front for longer than that after a short pause, and then blocked and free: the same connection
        a.playing(false); away.next("nothing"); a.playing(true); away.next("game 250900"); Thread.sleep(400);
        away.hear(SteamWire.PLAYING_STATE, new SteamWire.Out().number(2, 1)); away.next("nothing"); away.quiet("blocked for long");
        away.hear(SteamWire.PLAYING_STATE, new SteamWire.Out().number(2, 0)); away.next("game 250900"); is(away.opened, 2, "opened");
        // back after the process was frozen, with the connection still there: not trusted
        a.playing(false); synchronized (a) { Thread.sleep(400); a.playing(true); } for (String s; !(s = String.valueOf(away.said.poll(5, TimeUnit.SECONDS))).equals(in); ) yes(!s.equals("null"), "the same connection after a freeze");
        away.next("game 250900"); is(away.opened, 3, "opened");

        // signed in somewhere else in its place: not taken back either
        Fake e = new Fake(); playing(e).playing(true); e.next(in); e.next("game 250900");
        e.hear(SteamWire.LOGGED_OFF, new SteamWire.Out().number(1, 6)); e.last.close(); e.quiet("elsewhere"); is(e.opened, 1, "opened");

        // a key that is no longer good is not tried again; any other answer is
        Fake no = new Fake(); no.result = 5; SteamPlaying q = playing(no);
        q.playing(true); no.next(in); no.quiet("refused"); q.playing(false); q.playing(true); no.quiet("refused, again in front"); is(no.opened, 1, "opened");
        Fake later = new Fake(); later.result = 48; playing(later).playing(true); later.next(in); later.result = 1; later.next(in); later.next("game 250900");

        // no network when the game starts, then there is
        Fake off = new Fake(); off.down = true; playing(off).playing(true); off.quiet("no network"); off.down = false; off.next(in); off.next("game 250900");

        // lost after a good while: back after the first wait, however many failures there were before. One that never holds is asked less and less
        List<String> log = java.util.Collections.synchronizedList(new ArrayList<>());
        Fake far = new Fake(); far.down = true; new SteamPlaying(far, log::add, APP, WHO, "key", "test", 1234, 100, SteamPlaying.IDLE).playing(true);
        for (int i = 0; far.opened < 4; i++) { yes(i < 1000, "not asked again"); Thread.sleep(5); }
        far.down = false; far.next(in); far.next("game 250900"); Thread.sleep(1800);
        long lost = System.nanoTime(); far.last.close(); far.next(in); long back = (System.nanoTime() - lost) / 1_000_000;
        yes(back >= 90 && back < 1200, "back after " + back + " ms"); yes(log.stream().anyMatch(s -> s.matches("lost after [1-9] s: closed by Steam")), "the log: " + log);
        for (int i = 0; i < 3; i++) { far.next("game 250900"); lost = System.nanoTime(); far.last.close(); far.next(in); }
        back = (System.nanoTime() - lost) / 1_000_000; yes(back >= 750, "asked again after " + back + " ms only");

        // lost while saying something: the log does not put it on Steam
        log.clear(); Fake cut = new Fake(); SteamPlaying c = new SteamPlaying(cut, log::add, APP, WHO, "key", "test", 1234, 20, SteamPlaying.IDLE);
        c.playing(true); cut.next(in); cut.next("game 250900"); cut.broken = true; c.playing(false); c.playing(true);
        if (cut.broken) { c.playing(false); for (int i = 0; cut.broken; i++) { yes(i < 1000, "nothing sent"); Thread.sleep(5); } c.playing(true); }
        cut.next(in); cut.next("game 250900"); yes(log.stream().anyMatch(s -> s.matches("lost after \\d s: sending: IOException")), "the log: " + log);

        // the end of the one before, heard late: the one now open stays
        Fake late = new Fake(); SteamPlaying d = playing(late, 300); d.playing(true); late.next(in); late.next("game 250900");
        late.slow = true; Fake.End old = late.last; d.playing(false); late.next("nothing"); late.next("out");
        d.playing(true); late.next(in); late.next("game 250900"); old.end(); late.quiet("the old one ended"); is(late.opened, 2, "opened");

        // the profile's name: with the answer to signing in, or later; none, or one that cannot be read, and the time counts all the same
        byte[][] names = { new SteamWire.Out().text(1, "Rabscuttle").text(2, "FR").done(), new SteamWire.Out().text(2, "FR").done(), new SteamWire.Out().text(1, "").done(), { 10, 99, 'x' } };
        for (int i = 0; i < names.length; i++) for (boolean together : new boolean[] { true, false }) {
            log.clear(); Fake n = new Fake(); if (together) n.name = names[i];
            List<String> told = java.util.Collections.synchronizedList(new ArrayList<>());
            new SteamPlaying(n, new SteamPlaying.Log() { public void say(String s) { log.add(s); } public void name(String s) { told.add(s); } }, APP, WHO, "key", "test", 1234, 20, SteamPlaying.IDLE).playing(true); n.next(in); n.next("game 250900");
            if (!together) n.last.in.add(SteamWire.frame(SteamWire.ACCOUNT_INFO, SteamWire.header(WHO, 77), names[i]));
            String want = i == 0 ? "Steam: the profile's name is here" : "Steam: no profile name";
            for (int k = 0; !log.contains(want); k++) { yes(k < 400, "name " + i + ", " + together + ": " + log); Thread.sleep(5); }
            n.quiet("after the name"); is(n.opened, 1, "opened"); is(told, i == 0 ? Arrays.asList("Rabscuttle") : Arrays.asList(), "the name told"); yes(!log.toString().contains("Rabscuttle"), "the name in the log");
        }

        // the beats that keep it open
        Fake b = new Fake(); b.beat = 1; playing(b).playing(true); b.next(in); b.next("game 250900"); b.next("beat"); b.next("beat");
    }

    static void wire() throws Exception {
        long[] numbers = { 0, 1, 127, 128, 300, 0xffffffffL, Long.MAX_VALUE, -1 };
        for (long n : numbers) {
            is(SteamWire.number(new SteamWire.Out().number(3, n).done(), 3, 9), n, "a number");
            is(SteamWire.number(new SteamWire.Out().fixed64(200, n).done(), 200, 9), n, "a fixed one");
        }
        is(SteamWire.number(new SteamWire.Out().number(1, 5).done(), 2, 9), 9L, "one that is not there");
        yes(Arrays.equals(new SteamWire.Out().number(1, 300).text(2, "é").done(), new byte[] { 8, (byte) 0xac, 2, 18, 2, (byte) 0xc3, (byte) 0xa9 }), "the bytes");
        yes(Arrays.equals(SteamWire.played(APP, WHO, 7), new byte[] { 10, 17, 17, 0x14, (byte) 0xd4, 3, 0, 0, 0, 0, 0, 72, 7, 96, (byte) 0x80, (byte) 0xd0, (byte) 0xac, (byte) 0xf3, 14, 16, 16 }), "the game: " + Arrays.toString(SteamWire.played(APP, WHO, 7)));

        // several in one, compressed and not
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        for (int k = 5; k < 8; k++) { byte[] m = SteamWire.frame(k, new byte[0], new byte[] { (byte) k }); all.write(new byte[] { (byte) m.length, 0, 0, 0 }); all.write(m); }
        ByteArrayOutputStream z = new ByteArrayOutputStream();
        try (java.util.zip.GZIPOutputStream g = new java.util.zip.GZIPOutputStream(z)) { g.write(all.toByteArray()); }
        for (byte[] b : new byte[][] { new SteamWire.Out().bytes(2, all.toByteArray()).done(), new SteamWire.Out().number(1, all.size()).bytes(2, z.toByteArray()).done() }) {
            byte[] bundle = SteamWire.frame(SteamWire.MULTI, new byte[0], b);
            List<Integer> kinds = new ArrayList<>();
            for (SteamWire.Message m : SteamWire.split(bundle)) { kinds.add(m.kind); is((int) m.body[0], m.kind, "its body"); }
            is(kinds, Arrays.asList(5, 6, 7), "a bundle");
            // cut anywhere, it is refused and nothing else happens
            for (int n = 0; n < bundle.length; n++) try { SteamWire.split(Arrays.copyOf(bundle, n)); } catch (IOException good) { }
        }
        yes(SteamWire.split(new byte[] { 5, 0, 0, 0, 1, 2, 3 }).isEmpty(), "the old kind");
    }

    static void line() throws Exception {
        is(SteamLine.servers("{\"endpoint\":\"cmp1-a.steamserver.net:443\",\"x\":1},{\"endpoint\":\"evil.net:443\"},{\"endpoint\":\"steamserver.net.evil.net:443\"},{\"endpoint\":\"b.steampowered.com:27019\"}")
                .stream().map(s -> s[0] + " " + s[1]).collect(java.util.stream.Collectors.toList()), Arrays.asList("cmp1-a.steamserver.net 443", "b.steampowered.com 27019"), "only Steam's");
        for (int n : new int[] { 0, 1, 125, 126, 65535, 65536 }) {
            byte[] b = new byte[n]; new java.util.Random(n).nextBytes(b);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            new SteamLine(() -> { }, new ByteArrayInputStream(new byte[0]), o).send(b);
            yes((o.toByteArray()[1] & 128) != 0, "not masked");
            SteamLine back = new SteamLine(() -> { }, new ByteArrayInputStream(o.toByteArray()), new ByteArrayOutputStream());
            yes(Arrays.equals(back.receive(), b), "there and back, " + n); yes(back.receive() == null, "the end");
        }
        // in two pieces, with a ping between them that has to be answered
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        SteamLine l = new SteamLine(() -> { }, new ByteArrayInputStream(new byte[] { 2, 1, 'a', (byte) 0x89, 1, 'p', (byte) 0x80, 1, 'b', (byte) 0x88, 0 }), o);
        is(new String(l.receive()), "ab", "two pieces"); is(o.toByteArray()[0] & 255, 0x8a, "the ping's answer"); yes(l.receive() == null, "closed");
        try { new SteamLine(() -> { }, new ByteArrayInputStream("HTTP/1.1 403 No\r\n\r\n".getBytes()), o).greet("h"); yes(false, "greeted by a refusal"); } catch (IOException good) { }
    }
}
