class_name PassiveBotStrategy
extends BotStrategy
## Passive fallback bot strategy (mirrors Java DefaultBotStrategy).


func get_strategy_name() -> String:
	return "Passive Bot"


func take_turn(_session: GameSession, _player: PlayerData) -> void:
	pass
