package dev.mobilecodex.app;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import java.io.File;
import java.nio.file.Files;
import java.util.List;
import static org.junit.Assert.*;
public class LinuxCodexRuntimeTest {
 @Rule public TemporaryFolder tmp = new TemporaryFolder();
 @Test public void selectionRequiresEnabledValidMarkerAndExecutable() throws Exception {
  File files=tmp.newFolder(); boolean[] enabled={false};
  LinuxCodexRuntime runtime=new LinuxCodexRuntime(files,files,()->enabled[0]);
  File store=new File(files,"codex-linux-releases"); store.mkdirs();
  File release=new File(store,"0.178.0");
  File bin=new File(release,"package/vendor/aarch64-unknown-linux-musl/bin/codex"); bin.getParentFile().mkdirs(); bin.createNewFile();
  File marker=new File(store,"current");Files.write(marker.toPath(),"0.178.0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
  assertNull(runtime.selected()); enabled[0]=true;assertEquals(release,runtime.selected());
  runtime.reject(release);assertNull(runtime.selected());
  Files.write(marker.toPath(),"../escape".getBytes(java.nio.charset.StandardCharsets.US_ASCII));assertNull(runtime.selected());
 }
 @Test public void serverKeepsAccountAndProjectPathsAndStderrSeparate() throws Exception {
  File files=tmp.newFolder();File home=tmp.newFolder();File cwd=tmp.newFolder();
  LinuxCodexRuntime runtime=new LinuxCodexRuntime(files,files,()->true);
  ProcessBuilder b=runtime.server(files,home,cwd,List.of("app-server","--listen","stdio://"));
  assertEquals(home.toString(),b.environment().get("CODEX_HOME"));
  assertTrue(b.command().contains(cwd+":"+cwd));assertFalse(b.redirectErrorStream());
  assertFalse(b.command().contains("--dangerously-bypass-approvals-and-sandbox"));
 }
}
