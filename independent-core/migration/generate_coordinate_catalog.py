#!/usr/bin/env python3
"""Extract reproducible, offline 2D operations the app can evaluate from PROJ 9.6 / EPSG v12.004."""

import argparse
import math
from pathlib import Path
import warnings
from functools import lru_cache

from pyproj import CRS, Transformer, database, get_ellps_map, network, proj_version_str
from pyproj.enums import PJType, TransformDirection
from pyproj.transformer import TransformerGroup

ELLIPSOIDS = get_ellps_map()
WGS = CRS.from_epsg(4326)


def intervals(west, east):
    return ((west, east),) if west <= east else ((west, 180), (-180, east))


def intersection(a, b):
    south, north = max(a[1], b[1]), min(a[3], b[3])
    if south >= north:
        return None
    areas = sorted(set((max(w, x), min(e, y)) for w, e in intervals(a[0], a[2])
                       for x, y in intervals(b[0], b[2]) if max(w, x) < min(e, y)))
    if len(areas) == 2 and areas[0][0] == -180 and areas[1][1] == 180:
        return areas[1][0], south, areas[0][1], north
    if not areas:
        return None
    west, east = max(areas, key=lambda span: span[1] - span[0])
    return west, south, east, north


def box_area(bounds):
    return sum(e - w for w, e in intervals(bounds[0], bounds[2])) * (
        math.sin(math.radians(bounds[3])) - math.sin(math.radians(bounds[1])))


def parse(definition):
    def step(text):
        return dict((key, value or True) for item in text.removeprefix('+').split()
                    for key, _, value in [item.lstrip('+').partition('=')])
    pieces = definition.replace(' +step ', ' step ').split(' step ')
    return [step(piece) for piece in pieces[1:]] if pieces[0] in ('proj=pipeline', '+proj=pipeline') else [step(definition)]


def ellipsoid(values):
    if 'ellps' in values:
        axes = ELLIPSOIDS[values['ellps']]
    elif 'R' in values:
        return float(values['R']), float(values['R'])
    else:
        axes = values
    a = float(axes['a'])
    return a, float(axes['b']) if 'b' in axes else a * (1 - 1 / float(axes['rf']))


@lru_cache(maxsize=None)
def datum_steps(authority, code):
    target = CRS.from_authority(authority, code)
    if len(target.axis_info) != 2 or any(axis.unit_name != 'degree' for axis in target.axis_info):
        return []
    with warnings.catch_warnings():
        warnings.simplefilter('ignore', UserWarning)
        candidates = TransformerGroup(WGS, target, always_xy=True, allow_ballpark=False).transformers
    result = []
    for t in candidates:
        pieces = parse(t.definition)
        if [piece['proj'] for piece in pieces] == ['noop']:
            params = ()
        elif [piece['proj'] for piece in pieces] == ['unitconvert', 'push', 'cart', 'helmert', 'cart', 'pop', 'unitconvert']:
            into_cart, h, out_of_cart = pieces[2:5]
            allowed = {'proj', 'inv', 'x', 'y', 'z', 'rx', 'ry', 'rz', 's', 'convention'}
            if set(h) - allowed or 'inv' in into_cart or 'inv' not in out_of_cart:
                continue
            if set(into_cart) - {'proj', 'ellps', 'a', 'b', 'rf', 'R'} or set(out_of_cart) - {'proj', 'inv', 'ellps', 'a', 'b', 'rf', 'R'}:
                continue
            if pieces[0] != {'proj':'unitconvert','xy_in':'deg','xy_out':'rad'} or pieces[-1] != {'proj':'unitconvert','xy_in':'rad','xy_out':'deg'}:
                continue
            rotation = -1 if h.get('convention') == 'coordinate_frame' else 1
            params = (*ellipsoid(into_cart), *ellipsoid(out_of_cart),
                      *(float(h.get(k, 0)) for k in ('x', 'y', 'z')),
                      *(rotation * float(h.get(k, 0)) for k in ('rx', 'ry', 'rz')),
                      float(h.get('s', 0)), int('inv' in h))
        else:
            continue
        if t.area_of_use is not None:
            result.append((t, params, t.area_of_use.bounds))
    return result


def projection(base, target):
    if not target.is_projected:
        e = target.ellipsoid
        return None, 'geog', (e.semi_major_metre, e.semi_minor_metre, 0, 0, 1, 0, 0, 0, 0)
    convert = Transformer.from_crs(base, target, always_xy=True, allow_ballpark=False)
    steps = parse(convert.definition)
    basic = {'proj', 'lat_0', 'lon_0', 'k', 'k_0', 'x_0', 'y_0', 'ellps', 'a', 'b', 'rf', 'R'}
    options = {'utm': {'zone', 'south'}, 'tmerc': set(), 'lcc': {'lat_1', 'lat_2'},
               'stere': {'lat_ts'}, 'merc': {'lat_ts'}, 'webmerc': set(), 'eqc': {'lat_ts'}}
    methods = [step for step in steps if step['proj'] in options]
    if len(methods) != 1 or any(step['proj'] not in {*options, 'unitconvert'} for step in steps):
        return None
    p = methods[0]
    method = p['proj']
    if set(p) - basic - options[method]:
        return None
    a, b = ellipsoid(p)
    lat, lon, x, y = (float(p.get(key, 0)) for key in ('lat_0','lon_0','x_0','y_0'))
    k = float(p.get('k', p.get('k_0', 1)))
    first = float(p.get('lat_1', 0))
    second = float(p.get('lat_2', first))
    if method == 'utm':
        method, lon, k, x, y = 'tmerc', int(p['zone'])*6-183, .9996, 500000, 10000000 if 'south' in p else 0
    elif method == 'stere':
        if abs(lat) != 90:
            return None
        first = float(p.get('lat_ts', 0))
    elif method == 'merc' and 'lat_ts' in p:
        phi = math.radians(float(p['lat_ts']))
        k = math.cos(phi) / math.sqrt(1 - (1 - (b/a)**2)*math.sin(phi)**2)
    elif method == 'eqc':
        k = math.cos(math.radians(float(p.get('lat_ts', 0))))
    return convert, method, (a,b,lat,lon,k,x,y,first,second)


def label_axes(target):
    first, second = target.axis_info
    order = ((first.direction, second.direction), (first.abbrev.upper(), second.abbrev.upper()))
    swap = order[0] == ('north', 'east') or order[1] == ('N', 'E')
    if not swap and order[0] != ('east', 'north') and order[1] != ('E', 'N'):
        return None
    if first.unit_name != second.unit_name:
        return None
    unit = {'metre':'м','US survey foot':'ftUS','foot':'ft','degree':'°'}.get(first.unit_name)
    if unit is None:
        return None
    return swap, first.abbrev, second.abbrev, unit, first.unit_conversion_factor if target.is_projected else 1


def record(code):
    target = CRS.from_epsg(code)
    if len(target.axis_info) != 2 or target.area_of_use is None:
        return None
    axes = label_axes(target)
    if axes is None:
        return None
    base = target.geodetic_crs if target.is_projected else target
    authority = base.to_authority()
    if authority is None:
        return None
    supported = projection(base, target)
    if supported is None:
        return None
    convert, method, params = supported
    bounds = target.area_of_use.bounds
    options = [(datum, shift, extent) for datum,shift,area in datum_steps(*authority)
               if (extent := intersection(bounds, area)) is not None]
    if not options:
        return None
    datum, shift, bounds = max(options, key=lambda op: (round(box_area(op[2]),9), -op[0].accuracy if op[0].accuracy >= 0 else -10000))
    swap, axis1, axis2, unit, unit_scale = axes
    name = target.name
    if name.startswith('Pulkovo 1942 / '):
        name = 'СК-42 / ' + name.removeprefix('Pulkovo 1942 / ')
        name = name.replace('Gauss-Kruger zone ', 'Гаусс — Крюгер, зона ').replace('Gauss-Kruger CM ', 'Гаусс — Крюгер, меридиан ')
    if code == 4284:
        name = 'СК-42 / Pulkovo 1942'
    data = [code,name,int(swap),axis1,axis2,unit,unit_scale,datum.accuracy,datum.description,
            numbers(bounds),method,numbers(params),numbers(shift)]
    points = []
    west,south,east,north = bounds
    span = east-west if east>=west else east+360-west
    for dx,dy in ((.5,.5),(.17,.21),(.81,.79)):
        lon=(west+span*dx+180)%360-180
        lat=south+(north-south)*dy
        angle=datum.transform(lon,lat,errcheck=True)
        xy=convert.transform(*angle,errcheck=True) if convert else angle
        recovered=convert.transform(*xy,direction=TransformDirection.INVERSE,errcheck=True) if convert else xy
        recovered=datum.transform(*recovered,direction=TransformDirection.INVERSE,errcheck=True)
        if swap:
            xy=xy[::-1]
        if any(not math.isfinite(v) for v in (*xy,*recovered)):
            return None
        points.append(numbers((code,lat,lon,*xy,recovered[1],recovered[0])))
    return '\t'.join(str(value).replace('\t',' ') for value in data), points


def numbers(values):
    return ' '.join(map(str, values))


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--catalog',type=Path,required=True)
    p.add_argument('--checks',type=Path,required=True)
    p.add_argument('--exclude',type=Path,help='EPSG codes refused by the application conformance checks')
    args = p.parse_args()
    if proj_version_str != '9.6.0' or database.get_database_metadata('EPSG.VERSION') != 'v12.004':
        p.error('Use PROJ 9.6.0 and EPSG v12.004 to regenerate this snapshot')
    network.set_network_enabled(False)
    excluded = set(map(int,args.exclude.read_text().split())) if args.exclude else set()
    codes = sorted({int(code) for kind in (PJType.GEOGRAPHIC_2D_CRS,PJType.PROJECTED_CRS)
                    for code in database.get_codes('EPSG',kind,allow_deprecated=True)} - excluded)
    header = '# PROJ 9.6.0 | EPSG v12.004 | offline horizontal operations\n'
    with args.catalog.open('w',encoding='utf-8') as catalog,args.checks.open('w',encoding='utf-8') as checks:
        catalog.write(header)
        checks.write(header)
        total=0
        for code in codes:
            try:
                output = record(code)
            except (ValueError, LookupError, TypeError, ArithmeticError, RuntimeError):
                continue
            if output is not None:
                row, points = output
                catalog.write(row+'\n')
                checks.write('\n'.join(points)+'\n')
                total+=1
    print(f'{total} CRS with three independent PROJ controls each')


if __name__ == '__main__':
    main()
