"""Se marier : l'alliance d'Azra Lazarus, la cérémonie du prêtre d'Amakna et le divorce."""
from .script import reply, say_only

RING_OFFER, PRIEST_OFFER = 659, 2951
GOLD, WEDDING_RING = 313, 1501
say_only(RING_OFFER, 562)
reply(562, take=[(GOLD, 25)], kamas=1000, give=[(WEDDING_RING, 1)])

reply(518, service='MARRY')
say_only(PRIEST_OFFER, 2591, 2592)
reply(2591, kamas=50_000, service='DIVORCE')
