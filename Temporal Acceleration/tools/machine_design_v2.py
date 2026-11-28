"""Second preview direction: flat sprites, very thin cards and painted cube faces.
Not production assets. Cube texels are expanded into quads solely for the draft renderer.
"""
from copy import deepcopy

DARK = '#172630'
STEEL = '#526c7b'
CYAN = '#48c5d4'
ICE = '#bcf2ed'
BRASS = '#b78b50'


def grid(color=None):
    return [[color for _ in range(16)] for _ in range(16)]


def rect(image, x0, y0, x1, y1, color):
    for y in range(y0, y1):
        for x in range(x0, x1):
            image[y][x] = color


def cube(textures):
    parts = []
    for face, image in textures.items():
        for y, row in enumerate(image):
            for x, color in enumerate(row):
                if color is None:
                    continue
                a, b = {
                    'south': ([x, 15-y, 16], [x+1, 16-y, 16.001]),
                    'north': ([15-x, 15-y, -.001], [16-x, 16-y, 0]),
                    'east': ([16, 15-y, 15-x], [16.001, 16-y, 16-x]),
                    'west': ([-.001, 15-y, x], [0, 16-y, x+1]),
                    'up': ([x, 16, y], [x+1, 16.001, y+1]),
                    'down': ([x, -.001, 15-y], [x+1, 0, 16-y]),
                }[face]
                parts.append({'from': a, 'to': b, 'color': color, 'only_face': face})
    return parts


def sprite(image):
    return [{'from': [x, 15-y, 7.65], 'to': [x+1, 16-y, 8.35], 'color': color}
            for y, row in enumerate(image) for x, color in enumerate(row) if color is not None]


def link(advanced=False):
    image = grid()
    rect(image, 3, 2, 12, 14, '#263844')
    rect(image, 4, 1, 11, 15, '#263844')
    rect(image, 4, 2, 11, 14, '#6c8792')
    rect(image, 5, 3, 10, 13, '#243c48')
    rect(image, 4, 2, 7, 3, '#c6a167')
    rect(image, 9, 12, 11, 14, '#b78b50')
    if not advanced:
        # Four brackets and one center point: a location, not a clock or compass.
        for x, y, sx, sy in [(5, 5, 1, 1), (9, 5, -1, 1), (5, 10, 1, -1), (9, 10, -1, -1)]:
            image[y][x] = CYAN; image[y][x+sx] = CYAN; image[y+sy][x] = CYAN
        rect(image, 7, 7, 8, 9, ICE)
    else:
        # Two overlapping coordinate areas, drawn into the face, not raised.
        for x0, y0, color in [(4, 5, '#6fbed2'), (7, 8, '#d3bd86')]:
            rect(image, x0, y0, x0+4, y0+1, color)
            rect(image, x0, y0+3, x0+4, y0+4, color)
            rect(image, x0, y0, x0+1, y0+4, color)
            rect(image, x0+3, y0, x0+4, y0+4, color)
    return sprite(image)


def controller():
    image = grid('#384b58')
    rect(image, 1, 1, 15, 15, '#697f8a')
    rect(image, 2, 2, 14, 14, '#111d27')
    # Flat braced corners: silhouette remains a perfect 16x16x16 cube.
    for x, y in [(1, 1), (12, 1), (1, 12), (12, 12)]:
        rect(image, x, y, x+3, y+3, '#8197a0')
        rect(image, x+1, y+1, x+2, y+2, '#b6c8c9')
    # Original branching circuit matrix, inspired by AE2's visual language.
    for a in [(4,3,7,4), (4,3,5,7), (3,6,5,7), (9,3,12,4), (11,3,12,7), (11,6,13,7),
              (3,9,5,10), (4,9,5,13), (4,12,7,13), (11,9,13,10), (11,9,12,13), (9,12,12,13)]:
        rect(image, *a, '#3b8f9e')
    for a in [(5,5,7,6), (6,5,7,7), (9,5,11,6), (9,5,10,7),
              (5,10,7,11), (6,9,7,11), (9,10,11,11), (9,9,10,11)]:
        rect(image, *a, '#65d6df')
    rect(image, 7, 7, 9, 9, ICE)
    for x, y in [(7,3), (8,12), (3,8), (12,7)]: image[y][x] = '#d8b27c'
    return cube({face: image for face in ('south','north','east','west','up','down')})


def stone(seed=0):
    image = grid()
    for y in range(16):
        for x in range(16):
            value = 102+((x*17+y*29+seed*13) % 5-2)*4
            image[y][x] = '#'+''.join(f'{v:02x}' for v in (value-6, value, value+3))
    return image


def generator():
    front = stone()
    # Two familiar vanilla-style furnace openings. Everything is painted flat.
    rect(front, 2, 2, 14, 7, '#7e898e')
    rect(front, 3, 3, 13, 6, '#242c31')
    rect(front, 4, 4, 12, 6, '#151e24')
    rect(front, 2, 8, 14, 15, '#7e898e')
    rect(front, 3, 9, 13, 14, '#1a232a')
    for x, h in [(4,3),(6,4),(8,3),(10,4)]:
        rect(front, x, 14-h, x+2, 14, '#c26835')
        rect(front, x, 15-h, x+1, 14, '#efad4e')
    rect(front, 4, 13, 12, 14, '#f2d17b')
    rect(front, 1, 0, 15, 1, '#808b90')
    rect(front, 1, 15, 15, 16, '#414c54')
    side = stone(2)
    for y in [0, 5, 10, 15]: rect(side, 0, y, 16, y+1, '#535f66')
    for x, y in [(5,1),(11,1),(3,6),(9,6),(6,11),(13,11)]: rect(side,x,y,x+1,min(15,y+4),'#535f66')
    top = stone(3)
    for a in [(0,0,16,1),(0,15,16,16),(0,0,1,16),(15,0,16,16)]: rect(top,*a,'#535f66')
    return cube({'south':front,'north':side,'east':side,'west':side,'up':top,'down':side})


def upgrade(kind):
    image = grid()
    rect(image, 4, 2, 12, 13, '#263844')
    rect(image, 3, 2, 4, 13, STEEL)
    rect(image, 12, 2, 13, 13, STEEL)
    rect(image, 4, 2, 12, 3, BRASS)
    rect(image, 4, 12, 12, 13, BRASS)
    for x in [5, 8, 11]: rect(image, x, 13, x+1, 15, '#e3bd79')
    if kind == 'expansion_matrix':
        for x in [5, 9]:
            for y in [5, 9]: rect(image, x, y, x+2, y+2, '#d9bb6b')
    elif kind == 'range_extender':
        rect(image, 5, 9, 11, 10, BRASS)
        rect(image, 5, 6, 6, 9, '#68c4b9')
        rect(image, 8, 4, 9, 9, '#68c4b9')
        rect(image, 10, 6, 11, 9, '#68c4b9')
    elif kind == 'speed_booster':
        for x in [5, 8]:
            for dx, dy in [(0,0),(1,1),(2,2),(1,3),(0,4)]: image[5+dy][x+dx] = '#e3a15d'
    elif kind == 'creative_speed_booster':
        for x,y in [(5,6),(6,5),(7,6),(8,7),(9,8),(10,9),(11,8),(11,6),(10,5),(9,6),(8,7),(7,8),(6,9),(5,8)]:
            image[y][x] = '#bd9fe9'
    else:
        rect(image, 5, 5, 11, 11, '#9fc8a1')
        rect(image, 6, 6, 10, 10, '#263844')
        rect(image, 7, 4, 9, 5, BRASS)
        rect(image, 7, 8, 9, 9, ICE)
    return sprite(image)


def revise(models):
    models = deepcopy(models)
    models[0] = ('target_link', 'Target Link', 'Une plaquette fine : un repère de position gravé.', link())
    models[1] = ('advanced_target_link', 'Advanced Target Link', 'Même sceau fin, deux zones superposées pour A et B.', link(True))
    models[2] = ('temporal_controller', 'Temporal Controller', 'Cube pur et circuits cyan peints, inspirés du ME Controller.', controller())
    models[3] = ('fuel_generator', 'Fuel Generator', 'La silhouette du four classique, avec un foyer orange.', generator())
    for i in range(4, len(models)):
        models[i] = (models[i][0], models[i][1], 'Sprite plat comme les Links : motif peint, aucun relief.', upgrade(models[i][0]))
    return models
