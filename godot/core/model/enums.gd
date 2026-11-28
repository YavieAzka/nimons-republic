class_name BananaEnums
extends RefCounted
## Core enumerations, constants, and display/palette helpers for Banana Republic.

enum ResourceType {
	WOOD,
	BRICK,
	WHEAT,
	ORE,
	BANANA,
}

enum TerrainType {
	FOREST,
	HILL,
	FIELD,
	MOUNTAIN,
	BANANAGARDEN,
	DESERT,
}

enum PlayerColor {
	RED,
	BLUE,
	GREEN,
	YELLOW,
}

enum BuildingType {
	WATCHTOWER,
	LABORATORY,
}

enum CardType {
	KNIGHT,
	ROAD_BUILDING,
	MONOPOLY,
	VICTORY_POINT,
	CUSTOM,
}

enum TurnPhase {
	SETUP,
	ROLL,
	ROBBER_DISCARD,
	ROBBER_MOVE,
	ROBBER_STEAL,
	TRADE_BUILD,
	END,
	GAME_OVER,
}

enum SetupStep {
	DETERMINE_ORDER,
	ROUND1_SETTLEMENT,
	ROUND1_ROAD,
	ROUND2_SETTLEMENT,
	ROUND2_ROAD,
	DONE,
}

enum TradeDecision {
	ACCEPT,
	REJECT,
	COUNTER,
}

const ALL_RESOURCES: Array[int] = [
	ResourceType.WOOD,
	ResourceType.BRICK,
	ResourceType.WHEAT,
	ResourceType.ORE,
	ResourceType.BANANA,
]

const ALL_PLAYER_COLORS: Array[int] = [
	PlayerColor.RED,
	PlayerColor.BLUE,
	PlayerColor.GREEN,
	PlayerColor.YELLOW,
]


static func terrain_to_resource(terrain: int) -> int:
	match terrain:
		TerrainType.FOREST:
			return ResourceType.WOOD
		TerrainType.HILL:
			return ResourceType.BRICK
		TerrainType.FIELD:
			return ResourceType.WHEAT
		TerrainType.MOUNTAIN:
			return ResourceType.ORE
		TerrainType.BANANAGARDEN:
			return ResourceType.BANANA
		_:
			return -1


static func resource_name(res: int) -> String:
	match res:
		ResourceType.WOOD:
			return "WOOD"
		ResourceType.BRICK:
			return "BRICK"
		ResourceType.WHEAT:
			return "WHEAT"
		ResourceType.ORE:
			return "ORE"
		ResourceType.BANANA:
			return "BANANA"
		_:
			return "NONE"


static func resource_display_name(res: int) -> String:
	match res:
		ResourceType.WOOD:
			return "Wood"
		ResourceType.BRICK:
			return "Brick"
		ResourceType.WHEAT:
			return "Wheat"
		ResourceType.ORE:
			return "Ore"
		ResourceType.BANANA:
			return "Banana"
		_:
			return "None"


static func resource_from_name(text: String) -> int:
	match text.strip_edges().to_upper():
		"WOOD":
			return ResourceType.WOOD
		"BRICK":
			return ResourceType.BRICK
		"WHEAT":
			return ResourceType.WHEAT
		"ORE", "ROCK":
			return ResourceType.ORE
		"BANANA":
			return ResourceType.BANANA
		_:
			return -1


static func terrain_name(terrain: int) -> String:
	match terrain:
		TerrainType.FOREST:
			return "FOREST"
		TerrainType.HILL:
			return "HILL"
		TerrainType.FIELD:
			return "FIELD"
		TerrainType.MOUNTAIN:
			return "MOUNTAIN"
		TerrainType.BANANAGARDEN:
			return "BANANAGARDEN"
		TerrainType.DESERT:
			return "DESERT"
		_:
			return "DESERT"


static func terrain_display_name(terrain: int) -> String:
	match terrain:
		TerrainType.FOREST:
			return "Forest"
		TerrainType.HILL:
			return "Hill"
		TerrainType.FIELD:
			return "Field"
		TerrainType.MOUNTAIN:
			return "Mountain"
		TerrainType.BANANAGARDEN:
			return "Banana Garden"
		TerrainType.DESERT:
			return "Desert"
		_:
			return "Desert"


static func terrain_from_name(text: String) -> int:
	match text.strip_edges().to_upper():
		"FOREST":
			return TerrainType.FOREST
		"HILL":
			return TerrainType.HILL
		"FIELD":
			return TerrainType.FIELD
		"MOUNTAIN":
			return TerrainType.MOUNTAIN
		"BANANAGARDEN":
			return TerrainType.BANANAGARDEN
		"DESERT":
			return TerrainType.DESERT
		_:
			return TerrainType.DESERT


static func color_name(col: int) -> String:
	match col:
		PlayerColor.RED:
			return "RED"
		PlayerColor.BLUE:
			return "BLUE"
		PlayerColor.GREEN:
			return "GREEN"
		PlayerColor.YELLOW:
			return "YELLOW"
		_:
			return "RED"


static func color_from_name(text: String) -> int:
	match text.strip_edges().to_upper():
		"RED":
			return PlayerColor.RED
		"BLUE":
			return PlayerColor.BLUE
		"GREEN":
			return PlayerColor.GREEN
		"YELLOW":
			return PlayerColor.YELLOW
		_:
			return PlayerColor.RED


static func player_pigment_color(col: int) -> Color:
	# Refined studio-clay ceramic pigment tones used ONLY for highlights & ownership lens
	match col:
		PlayerColor.RED:
			return Color("#D6554E") # Terracotta Clay Red
		PlayerColor.BLUE:
			return Color("#427EC4") # Cobalt Porcelain Blue
		PlayerColor.GREEN:
			return Color("#509B5A") # Sage Botanical Green
		PlayerColor.YELLOW:
			return Color("#DFA832") # Ochre Gold Clay
		_:
			return Color("#999085")


static func robber_pigment_color() -> Color:
	return Color("#8C54AC") # Muted Studio Plum for Purple Nimon


static func resource_accent_color(res: int) -> Color:
	match res:
		ResourceType.WOOD:
			return Color("#6B8E55")
		ResourceType.BRICK:
			return Color("#C96B4B")
		ResourceType.WHEAT:
			return Color("#D8AF45")
		ResourceType.ORE:
			return Color("#778391")
		ResourceType.BANANA:
			return Color("#E5C43E")
		_:
			return Color("#B8B0A4")


static func card_display_name(ct: int) -> String:
	match ct:
		CardType.KNIGHT:
			return "Knight"
		CardType.ROAD_BUILDING:
			return "Road Building"
		CardType.MONOPOLY:
			return "Nimon Monopoly"
		CardType.VICTORY_POINT:
			return "Secret VP"
		_:
			return "Custom Card"


static func card_description(ct: int) -> String:
	match ct:
		CardType.KNIGHT:
			return "Move the Purple Nimon to any other terrain tile and steal 1 random resource from an adjacent opponent."
		CardType.ROAD_BUILDING:
			return "Place 2 Transport Pipes for free, following normal road connectivity rules."
		CardType.MONOPOLY:
			return "Name 1 resource type. All other players must hand over every card of that type to you."
		CardType.VICTORY_POINT:
			return "Worth 1 Victory Point. Counted immediately toward your secret victory total."
		_:
			return "Custom experiment card loaded via mod."


static func special_longest_road_description() -> String:
	return "Awarded to the first player with a continuous road of at least 5 Transport Pipes (+2 VP). Stolen if another player builds a strictly longer road."


static func special_largest_army_description() -> String:
	return "Awarded to the first player to play 3 Knight Cards (+2 VP). Stolen if another player plays strictly more Knight Cards."


static func dice_probability_dots(token: int) -> int:
	if token < 2 or token > 12 or token == 7:
		return 0
	return 6 - absi(7 - token)
