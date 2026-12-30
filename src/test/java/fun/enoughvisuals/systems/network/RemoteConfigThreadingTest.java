package fun.enoughvisuals.systems.network;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class RemoteConfigThreadingTest {
    @Test
    void gameStateSnapshotIsMarshalledToTheClientThreadBeforeReadingPanelsAndPlayer() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/network/RemoteConfig.java"));

        int hwid = source.indexOf("String hwid = HwidUtil.get();");
        int builder = source.indexOf("private String buildRequest(boolean prioritizeRealtime, String hwid)");
        int dispatch = source.indexOf("client.execute(() -> {", builder);
        int clientBuilder = source.indexOf(
                "buildRequestOnClientThread(client, prioritizeRealtime, hwid)", dispatch);
        int directModuleRead = source.indexOf("ModuleManager.getInstance().getModules()", clientBuilder);
        int webPanelRead = source.indexOf("webPanels.appendSync(root", clientBuilder);

        assertTrue(hwid >= 0 && hwid < builder,
                "OS machine identifier lookup must stay on the background sync worker");
        assertTrue(builder > hwid);
        assertTrue(dispatch > builder);
        assertTrue(clientBuilder > dispatch);
        assertTrue(directModuleRead > clientBuilder);
        assertTrue(webPanelRead > clientBuilder);
        assertTrue(source.contains("snapshot.get(2L, TimeUnit.SECONDS)"));
    }

    @Test
    void remoteResponseIsAppliedOnTheClientThreadAfterNetworkIoCompletes() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/network/RemoteConfig.java"));
        int network = source.indexOf("LauncherNetworkClient.sync(body)");
        int dispatch = source.indexOf("client.execute(() -> {", network);
        int apply = source.indexOf("apply(parsed)", dispatch);

        assertTrue(network >= 0);
        assertTrue(dispatch > network);
        assertTrue(apply > dispatch);
    }
}
