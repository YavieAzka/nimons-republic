class_name BotFactory
extends RefCounted
## Instantiates BotStrategy from built-in IDs ("passive", "builder", "greedy") or external .gd mod scripts.


static func create(strategy_id: String, custom_bot_scripts: Dictionary = {}) -> BotStrategy:
	match strategy_id.strip_edges().to_lower():
		"passive":
			return PassiveBotStrategy.new()
		"builder":
			return BuilderBotStrategy.new()
		"greedy":
			return GreedyBotStrategy.new()
		_:
			if custom_bot_scripts.has(strategy_id):
				var scr: Script = custom_bot_scripts[strategy_id]
				if scr != null:
					var inst = scr.new()
					if inst is BotStrategy:
						return inst
			if not strategy_id.is_empty() and ResourceLoader.exists(strategy_id):
				var scr := ResourceLoader.load(strategy_id) as Script
				if scr != null:
					var inst = scr.new()
					if inst is BotStrategy:
						return inst
			return BuilderBotStrategy.new()
