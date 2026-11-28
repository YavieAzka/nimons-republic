extends RefCounted
## Sample Custom Experiment Card Mod: Golden Harvest (+2 Banana from Bank).


func get_card_name() -> String:
	return "Golden Harvest"


func get_description() -> String:
	return "Receive 2 Banana cards immediately from the Bank (if available)."


func apply_custom_effect(session: GameSession, player: PlayerData) -> void:
	var take_amt: int = mini(2, session.economy.get_stock(BananaEnums.ResourceType.BANANA))
	if take_amt > 0:
		session.economy.take_resource(BananaEnums.ResourceType.BANANA, take_amt)
		player.add_resource(BananaEnums.ResourceType.BANANA, take_amt)
