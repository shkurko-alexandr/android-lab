"""Массовые правки карточек теории в *Topic.kt — для скриптов Claude (python3 с PYTHONPATH=tools).

По заголовку: insert_after, take (вырезать), append (в конец темы).
По коду id:   replace_card, remove_card, move_after, set_field (title / subtitle / analogy).
Kotlin-текст карточки передаётся готовым, с отступом 8 пробелов, как в файлах тем.
"""
import re
def insert_after(path, title, kotlin):
    s = open(path).read()
    m = re.search(r'        TheoryCard\(\n            title = "%s",\n.*?\n        \),\n' % re.escape(title), s, re.S)
    assert m, (path, title)
    s = s[:m.end()] + kotlin.strip('\n') + '\n' + s[m.end():]
    open(path, 'w').write(s)

def _block(s, title):
    import re
    m = re.search(r'        TheoryCard\(\n            title = "%s",\n.*?\n        \),\n' % re.escape(title), s, re.S)
    assert m, title
    return m

def take(path, title):
    """Вырезать карточку из файла, вернуть её текст."""
    s = open(path).read()
    m = _block(s, title)
    open(path, 'w').write(s[:m.start()] + s[m.end():])
    return m.group(0)

def append(path, kotlin):
    """Добавить карточки в конец списка cards."""
    s = open(path).read()
    end = s.rindex('    ),\n)')
    open(path, 'w').write(s[:end] + kotlin + s[end:])

def _by_id(s, cid):
    import re
    m = re.search(r'        TheoryCard\(\n            id = "%s",\n.*?\n        \),\n' % re.escape(cid), s, re.S)
    assert m, cid
    return m

def replace_card(path, cid, kotlin):
    s = open(path).read(); m = _by_id(s, cid)
    open(path, 'w').write(s[:m.start()] + kotlin.strip('\n') + '\n' + s[m.end():])

def remove_card(path, cid):
    s = open(path).read(); m = _by_id(s, cid)
    open(path, 'w').write(s[:m.start()] + s[m.end():]); return m.group(0)

def move_after(path, cid, after_id):
    block = remove_card(path, cid)
    s = open(path).read(); m = _by_id(s, after_id)
    open(path, 'w').write(s[:m.end()] + block + s[m.end():])

def set_field(path, cid, field, value):
    """Заменить однострочное поле карточки (title/subtitle/analogy)."""
    import re
    s = open(path).read(); m = _by_id(s, cid); block = m.group(0)
    new, n = re.subn(r'(            %s = )"(?:[^"\\]|\\.)*",\n' % field, lambda _: '            %s = "%s",\n' % (field, value), block, count=1)
    assert n == 1, (cid, field)
    open(path, 'w').write(s[:m.start()] + new + s[m.end():])
