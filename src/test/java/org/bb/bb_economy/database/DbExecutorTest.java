package org.bb.bb_economy.database;

import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DbExecutorTest {

    /** En solo, quitter un monde puis en rouvrir un arrete et relance le serveur dans le meme processus. */
    @Test
    void workIsStillAcceptedAfterAShutdown() throws Exception {
        assertEquals(1, DbExecutor.supply(() -> 1).get(5, TimeUnit.SECONDS));
        DbExecutor.shutdown();
        DbExecutor.shutdown();
        assertEquals(2, DbExecutor.supply(() -> 2).get(5, TimeUnit.SECONDS));
    }
}
