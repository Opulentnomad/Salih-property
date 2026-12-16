// Checks that the dataset signature code still works after R8 shrinking (docs/TESTING.md, "Release build").
// Uses only a key made on the spot and random bytes; no real data.
import com.sanad.hadith.core.datasetpackage.*;
import com.sanad.hadith.domain.dataset.DatasetRejected;
import java.io.*; import java.nio.file.*; import java.util.*;
public class Smoke {
  static int fails = 0;
  static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
  static String reject(byte[] pkg, List<TrustedKey> keys, File out) {
    try { PackageReader.INSTANCE.read(new ByteArrayInputStream(pkg), keys, out); return null; }
    catch (Exception x) { if (x instanceof DatasetRejected) return ((DatasetRejected) x).getStep().name(); throw new RuntimeException(x); }
  }
  public static void main(String[] a) throws Exception {
    // RFC 8032 test vector 1
    byte[] sk1 = Hex.INSTANCE.decode("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60");
    byte[] pk1 = Ed25519Keys.INSTANCE.publicKeyOf(sk1);
    check(Hex.INSTANCE.encode(pk1).equals("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a"), "RFC 8032 public key");
    byte[] sig1 = Ed25519Keys.INSTANCE.sign(sk1, new byte[0]);
    check(Hex.INSTANCE.encode(sig1).equals("e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b"), "RFC 8032 signature");
    check(Ed25519Keys.INSTANCE.verify(pk1, new byte[0], sig1), "verify valid");
    check(!Ed25519Keys.INSTANCE.verify(pk1, new byte[]{1}, sig1), "verify wrong message");
    File dir = Files.createTempDirectory("smoke").toFile();
    File db = new File(dir, "content.db"); byte[] data = new byte[200_000]; new Random(7).nextBytes(data); Files.write(db.toPath(), data);
    byte[] sk = Ed25519Keys.INSTANCE.newPrivateKey(new java.security.SecureRandom());
    TrustedKey key = new TrustedKey(Ed25519Keys.INSTANCE.publicKeyOf(sk), "smoke");
    TrustedKey other = new TrustedKey(Ed25519Keys.INSTANCE.publicKeyOf(Ed25519Keys.INSTANCE.newPrivateKey(new java.security.SecureRandom())), "other");
    PackageManifest m = new PackageManifest("smoke-neutral", "1.0.0", "smoke", "test", 0, 0L, "", 1, "x", 2, "1", "2026-12-16T00:00:00Z", "");
    ByteArrayOutputStream bo = new ByteArrayOutputStream(); PackageWriter.INSTANCE.write(db, m, sk, bo); byte[] pkg = bo.toByteArray();
    File out = new File(dir, "out.db");
    VerifiedPackage v = PackageReader.INSTANCE.read(new ByteArrayInputStream(pkg), List.of(key), out);
    check(Arrays.equals(Files.readAllBytes(out.toPath()), data) && v.getManifest().getDatasetId().equals("smoke-neutral"), "valid package reads back intact");
    check("SIGNATURE".equals(reject(pkg, List.of(other), out)), "wrong key refused at SIGNATURE");
    check("SIGNATURE".equals(reject(pkg, List.of(), out)), "no key refused at SIGNATURE");
    byte[] t = pkg.clone(); t[t.length / 2] ^= 1; String s = reject(t, List.of(key), out);
    check(s != null, "tampered content refused (" + s + ")");
    check(reject(Arrays.copyOf(pkg, pkg.length - 10), List.of(key), out) != null, "truncated refused");
    System.out.println(fails == 0 ? "ALL PASS" : fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
  }
}
