#!/usr/bin/env python3
"""Inspect an X8 native CDR container before testing it in CorelDRAW.

Checks the PRONOM CDRJ signature, RIFF boundaries, external record ranges and
the page/layer hierarchy. The report includes the master page. It does not
check how CorelDRAW renders the drawing or whether the objects can be edited.
"""

import argparse
from collections import Counter
import json
from pathlib import Path, PurePosixPath
from struct import unpack_from
from zipfile import BadZipFile, ZipFile


ROOT = 'content/root.dat'
STREAM_LIST = 'content/dataFileList.dat'


def layer_name(archive, stream_name, position, size):
    # In the PRONOM X8 sample, explicit layer names are UTF-16LE argument 1000
    # in the layer's loda record. Master-linked page layers can omit this field.
    if not 20 <= size <= 1024 * 1024:
        raise ValueError(f'Unexpected layer loda size at {stream_name}:{position}')
    with archive.open('content/data/' + stream_name) as stream:
        stream.seek(position)
        data = stream.read(size)
    length, count, offset_table, type_table = unpack_from('<4I', data)
    if (length != len(data) or not 20 <= offset_table <= type_table
            or offset_table + (count + 1) * 4 > type_table or type_table + count * 4 > length):
        raise ValueError(f'Invalid layer loda header at {stream_name}:{position}')
    offsets = unpack_from(f'<{count + 1}I', data, offset_table)
    types = unpack_from(f'<{count}I', data, type_table)
    if offsets[0] < type_table + count * 4 or offsets[-1] > length or sorted(offsets) != list(offsets):
        raise ValueError(f'Invalid layer loda offsets at {stream_name}:{position}')
    if 1000 not in types:
        return None
    index = count - 1 - types.index(1000)
    start, end = offsets[index:index + 2]
    if end - start < 2 or data[end - 2:end] != b'\x00\x00':
        raise ValueError(f'Invalid layer name at {stream_name}:{position}')
    return data[start:end - 2].decode('utf-16le')


def inspect(source):
    with ZipFile(source) as archive:
        names = archive.namelist()
        if len(set(names)) != len(names):
            raise ValueError('Duplicate ZIP entry names')
        if archive.getinfo(ROOT).file_size > 32 * 1024 * 1024:
            raise ValueError('CDR directory exceeds 32 MiB')
        if archive.getinfo(STREAM_LIST).file_size > 1024 * 1024:
            raise ValueError('CDR stream list exceeds 1 MiB')
        root = archive.read(ROOT)
        stream_names = archive.read(STREAM_LIST).decode('utf-8-sig').splitlines()
        streams = []
        for name in stream_names:
            if not name or PurePosixPath(name).name != name or '\\' in name or name in ('.', '..'):
                raise ValueError(f'Invalid CDR data stream name: {name!r}')
            entry = archive.getinfo('content/data/' + name)
            if entry.is_dir():
                raise ValueError(f'Expected a file for CDR data stream: {name!r}')
            streams.append(entry.file_size)
        return inspect_root(archive, root, stream_names, streams)


def inspect_root(archive, root, stream_names, streams):
    if len(root) < 12 or root[:4] != b'RIFF' or root[8:12] != b'CDRJ':
        raise ValueError('Expected the RIFF CDRJ directory of a native CorelDRAW X8 file')
    size, = unpack_from('<I', root, 4)
    if size + 8 != len(root):
        raise ValueError('CDR root RIFF length differs from its stored size')

    lists, leaves = Counter(), Counter()
    pages = []
    regions = [(12, len(root), b'', b'', None, None)]
    external = 0
    version = None
    while regions:
        offset, limit, parent, grandparent, page, layer = regions.pop()
        while offset < limit:
            if limit - offset < 8:
                raise ValueError(f'Truncated RIFF header at {offset}')
            tag, length = unpack_from('<4sI', root, offset)
            start = offset + 8
            end = start + length
            next_offset = end + length % 2
            if next_offset > limit:
                raise ValueError(f'{tag!r} at {offset} exceeds its parent list')
            if tag == b'LIST':
                if length < 4:
                    raise ValueError(f'Missing RIFF list type at {offset}')
                kind = root[start:start + 4]
                lists[kind.decode('ascii')] += 1
                child_page, child_layer = page, layer
                if kind == b'page':
                    child_page, child_layer = [], None
                    pages.append(child_page)
                elif kind == b'layr' and page is not None:
                    child_layer = {'name': None, 'object_records': 0}
                    page.append(child_layer)
                elif kind == b'obj ' and layer is not None:
                    layer['object_records'] += 1
                # Resume at the sibling after looking at the children in file order.
                regions.append((next_offset, limit, parent, grandparent, page, layer))
                regions.append((start + 4, end, kind, parent, child_page, child_layer))
                break
            else:
                leaves[tag.decode('ascii')] += 1
                if length == 16:
                    stream, count, position = unpack_from('<III', root, start)
                    if stream == 0xffffffff:
                        if count > 8:
                            raise ValueError(f'Invalid inline reference at {offset}')
                        if tag == b'vrsn' and count >= 2:
                            version, = unpack_from('<H', root, start + 8)
                    else:
                        if stream >= len(streams) or position + count > streams[stream]:
                            raise ValueError(f'{tag!r} at {offset} exceeds data stream {stream}')
                        external += 1
                        if tag == b'loda' and parent == b'lgob' and grandparent == b'layr' and layer is not None:
                            layer['name'] = layer_name(archive, stream_names[stream], position, count)
            offset = next_offset
    if version != 1800:
        raise ValueError(f'Expected the inline version 1800, found {version}')
    return {
        'signature': 'CDRJ',
        'version': version,
        'root_bytes': len(root),
        'data_streams': dict(zip(stream_names, streams)),
        'external_references_checked': external,
        'lists': dict(lists),
        'records': dict(leaves),
        'page_layers': pages,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('file', type=Path)
    args = parser.parse_args()
    try:
        result = inspect(args.file)
    except (BadZipFile, OSError, KeyError, ValueError) as error:
        parser.exit(1, f'{error}\n')
    print(json.dumps(result, indent=2, sort_keys=True))


if __name__ == '__main__':
    main()
