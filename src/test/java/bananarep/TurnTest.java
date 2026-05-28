package bananarep;

import bananarep.context.TurnContext;
import bananarep.infra.DiceService;
import bananarep.infra.GameEvent.EventType;
import bananarep.infra.GameEventBus;
import bananarep.infra.GameEventBus.SubscriptionToken;
import bananarep.interfaces.Player;
import bananarep.interfaces.TurnPhase;
import bananarep.manager.TurnManager;
import bananarep.model.board.ResourceType;
import bananarep.phase.EndPhase;
import bananarep.phase.RollPhase;
import bananarep.phase.TradePhase;

import org.junit.jupiter.api.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Turn System")
class TurnTest {

    // ----------------------------------------------------------------
    // Stubs
    // ----------------------------------------------------------------
    static class StubPlayer implements Player {
        final String name;
        StubPlayer(String n) { name = n; }
        public String getName()  { return name; }
        public String getColor() { return "BLUE"; }
        public int getResourceCount(ResourceType t)    { return 0; }
        public void addResource(ResourceType t, int a) {}
        public void removeResource(ResourceType t, int a) {}
    }

    static class StubTimerService extends bananarep.infra.TimerService {
        boolean started, stopped;
        Runnable capturedCallback;
        public void start(String n, Runnable cb) { started = true; capturedCallback = cb; }
        public void stop() { stopped = true; }
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------
    private TurnContext ctx(String... names) {
        List<Player> ps = new ArrayList<>();
        for (String n : names) ps.add(new StubPlayer(n));
        return new TurnContext(ps);
    }

    private DiceService dice(int d1, int d2) {
        DiceService d = new DiceService(); d.setManualRoll(d1, d2); return d;
    }

    @AfterEach
    void clearBus() { GameEventBus.getInstance().clearAll(); }

    // ----------------------------------------------------------------
    // TurnContext
    // ----------------------------------------------------------------

    @Nested @DisplayName("TurnContext")
    class TurnContextTest {
        @Test void pemainPertama()      { assertEquals("Alice", ctx("Alice","Bob").getCurrentPlayer().getName()); }
        @Test void advanceMaju()        { TurnContext c = ctx("Alice","Bob"); c.advanceTurn(); assertEquals("Bob", c.getCurrentPlayer().getName()); }
        @Test void advanceWrapAround()  { TurnContext c = ctx("Alice","Bob"); c.advanceTurn(); c.advanceTurn(); assertEquals("Alice", c.getCurrentPlayer().getName()); }
        @Test void isSetupPhaseAwal()   { assertTrue(ctx("Alice").isSetupPhase()); }
        @Test void setSetupPhase()      { TurnContext c = ctx("Alice"); c.setSetupPhase(false); assertFalse(c.isSetupPhase()); }
        @Test void setCurrentPhase()    { TurnContext c = ctx("Alice"); TurnPhase dummy = new TurnPhase(){public void enter(){}public void execute(){}public void exit(){}}; c.setCurrentPhase(dummy); assertNotNull(c.getCurrentPhase()); }
        @Test void setPlayerIndex()     { TurnContext c = ctx("A","B","C"); c.setCurrentPlayerIndex(2); assertEquals("C", c.getCurrentPlayer().getName()); }
        @Test void getTurnOrder()       { assertEquals(3, ctx("A","B","C").getTurnOrder().size()); }
    }

    // ----------------------------------------------------------------
    // RollPhase
    // ----------------------------------------------------------------

    @Nested @DisplayName("RollPhase")
    class RollPhaseTest {
        @Test void hasRolledFalseSebelumExecute() {
            RollPhase p = new RollPhase(ctx("Alice"), new DiceService()); p.enter(); assertFalse(p.hasRolled());
        }
        @Test void hasRolledTrueSetelahExecute() {
            RollPhase p = new RollPhase(ctx("Alice"), dice(3,4)); p.enter(); p.execute(); assertTrue(p.hasRolled());
        }
        @Test void lastRollTotalBenar() {
            RollPhase p = new RollPhase(ctx("Alice"), dice(5,3)); p.enter(); p.execute(); assertEquals(8, p.getLastRollTotal());
        }
        @Test void executeIdempoten() {
            DiceService d = new DiceService(); d.setManualRoll(2,2);
            RollPhase p = new RollPhase(ctx("Alice"), d); p.enter(); p.execute();
            int first = p.getLastRollTotal(); p.execute(); assertEquals(first, p.getLastRollTotal());
        }
        @Test void enterResetState() {
            RollPhase p = new RollPhase(ctx("Alice"), dice(1,1)); p.enter(); p.execute(); assertTrue(p.hasRolled()); p.enter(); assertFalse(p.hasRolled());
        }
        @Test void diceRolledEventDipublish() {
            List<Object> events = new ArrayList<>();
            SubscriptionToken t = GameEventBus.getInstance().subscribe(EventType.DICE_ROLLED, events::add);
            RollPhase p = new RollPhase(ctx("Alice"), dice(3,5)); p.enter(); p.execute();
            assertFalse(events.isEmpty());
            GameEventBus.getInstance().unsubscribe(t);
        }
        @Test void diceSeven_EventDipublish() {
            List<Object> events = new ArrayList<>();
            SubscriptionToken t = GameEventBus.getInstance().subscribe(EventType.DICE_SEVEN_ROLLED, events::add);
            RollPhase p = new RollPhase(ctx("Alice"), dice(3,4)); p.enter(); p.execute();
            assertFalse(events.isEmpty());
            GameEventBus.getInstance().unsubscribe(t);
        }
        @Test void lastRollNolSebelumExecute() {
            RollPhase p = new RollPhase(ctx("Alice"), new DiceService()); p.enter(); assertEquals(0, p.getLastRollTotal());
        }
    }

    // ----------------------------------------------------------------
    // TradePhase
    // ----------------------------------------------------------------

    @Nested @DisplayName("TradePhase")
    class TradePhasTest {
        @Test void enterMemulaiTimer() {
            StubTimerService timer = new StubTimerService();
            TradePhase p = new TradePhase(ctx("Alice"), timer, () -> {}); p.enter(); assertTrue(timer.started);
        }
        @Test void exitMenghentikanTimer() {
            StubTimerService timer = new StubTimerService();
            TradePhase p = new TradePhase(ctx("Alice"), timer, () -> {}); p.enter(); p.exit(); assertTrue(timer.stopped);
        }
        @Test void callbackTersimpan() {
            StubTimerService timer = new StubTimerService();
            AtomicBoolean called = new AtomicBoolean(false);
            new TradePhase(ctx("Bob"), timer, () -> called.set(true)).enter();
            assertNotNull(timer.capturedCallback);
            timer.capturedCallback.run();
            assertTrue(called.get());
        }
    }

    // ----------------------------------------------------------------
    // EndPhase
    // ----------------------------------------------------------------

    @Nested @DisplayName("EndPhase")
    class EndPhaseTest {
        @Test void majuKePemainBerikutnya() {
            TurnContext c = ctx("Alice","Bob"); new EndPhase(c).execute(); assertEquals("Bob", c.getCurrentPlayer().getName());
        }
        @Test void wrapAround() {
            TurnContext c = ctx("Alice","Bob"); c.advanceTurn(); new EndPhase(c).execute(); assertEquals("Alice", c.getCurrentPlayer().getName());
        }
        @Test void turnEndedDipublish() {
            List<Object> events = new ArrayList<>();
            SubscriptionToken t = GameEventBus.getInstance().subscribe(EventType.TURN_ENDED, events::add);
            new EndPhase(ctx("Alice","Bob")).execute();
            assertFalse(events.isEmpty());
            GameEventBus.getInstance().unsubscribe(t);
        }
        @Test void empatKaliKembaliKeAwal() {
            TurnContext c = ctx("A","B","C","D"); EndPhase p = new EndPhase(c);
            for (int i = 0; i < 4; i++) p.execute();
            assertEquals("A", c.getCurrentPlayer().getName());
        }
    }

    // ----------------------------------------------------------------
    // TurnManager
    // ----------------------------------------------------------------

    @Nested @DisplayName("TurnManager")
    class TurnManagerTest {

        @Test void rollBukan7PanggilProduction() {
            TurnContext c = ctx("Alice","Bob"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService(); d.setManualRoll(3,3);
            AtomicBoolean prodCalled = new AtomicBoolean(false), robCalled = new AtomicBoolean(false);
            TurnManager tm = new TurnManager(c, d, timer);
            tm.setOnProduction(() -> prodCalled.set(true));
            tm.setOnRobberActivated(() -> robCalled.set(true));
            tm.startNormalPlay(); tm.rollDice();
            assertTrue(prodCalled.get()); assertFalse(robCalled.get());
        }

        @Test void roll7PanggilRobber() {
            TurnContext c = ctx("Alice","Bob"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService(); d.setManualRoll(3,4);
            AtomicBoolean prodCalled = new AtomicBoolean(false), robCalled = new AtomicBoolean(false);
            TurnManager tm = new TurnManager(c, d, timer);
            tm.setOnProduction(() -> prodCalled.set(true));
            tm.setOnRobberActivated(() -> robCalled.set(true));
            tm.startNormalPlay(); tm.rollDice();
            assertTrue(robCalled.get()); assertFalse(prodCalled.get());
        }

        @Test void hasRolledThisTurn() {
            TurnContext c = ctx("Alice"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService(); d.setManualRoll(2,2);
            TurnManager tm = new TurnManager(c, d, timer);
            tm.startNormalPlay();
            assertFalse(tm.hasRolledThisTurn()); tm.rollDice(); assertTrue(tm.hasRolledThisTurn());
        }

        @Test void getLastDiceTotal() {
            TurnContext c = ctx("Alice"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService(); d.setManualRoll(4,5);
            TurnManager tm = new TurnManager(c, d, timer);
            tm.startNormalPlay(); tm.rollDice();
            assertEquals(9, tm.getLastDiceTotal());
        }

        @Test void endTurnMajuKePemainBerikutnya() {
            TurnContext c = ctx("Alice","Bob"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService(); d.setManualRoll(2,2);
            TurnManager tm = new TurnManager(c, d, timer);
            tm.startNormalPlay(); tm.rollDice(); tm.endTurn();
            assertEquals("Bob", tm.getCurrentPlayer().getName());
        }

        @Test void endTurnPanggilCheckVictory() {
            TurnContext c = ctx("Alice","Bob"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService(); d.setManualRoll(2,3);
            AtomicBoolean v = new AtomicBoolean(false);
            TurnManager tm = new TurnManager(c, d, timer);
            tm.setOnCheckVictory(() -> v.set(true));
            tm.startNormalPlay(); tm.rollDice(); tm.endTurn();
            assertTrue(v.get());
        }

        @Test void endTurnTidakJalanSaatSetup() {
            TurnContext c = ctx("Alice","Bob"); // isSetupPhase = true
            StubTimerService timer = new StubTimerService();
            TurnManager tm = new TurnManager(c, new DiceService(), timer);
            tm.endTurn();
            assertEquals("Alice", c.getCurrentPlayer().getName());
        }

        @Test void getCurrentPlayerKonsisten() {
            TurnContext c = ctx("Alice","Bob"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            TurnManager tm = new TurnManager(c, new DiceService(), timer);
            tm.startNormalPlay();
            assertEquals(c.getCurrentPlayer().getName(), tm.getCurrentPlayer().getName());
        }

        @Test void duaEndTurnKembaliKePertama() {
            TurnContext c = ctx("Alice","Bob"); c.setSetupPhase(false);
            StubTimerService timer = new StubTimerService();
            DiceService d = new DiceService();
            TurnManager tm = new TurnManager(c, d, timer);
            tm.startNormalPlay();
            d.setManualRoll(1,1); tm.rollDice(); tm.endTurn();
            d.setManualRoll(1,2); tm.rollDice(); tm.endTurn();
            assertEquals("Alice", tm.getCurrentPlayer().getName());
        }
    }
}