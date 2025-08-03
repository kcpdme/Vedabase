# Unified Navigation System Using TextIndex + Texts Tables

This document explains the complete navigation architecture using:
- `textindex` table for all navigation (books → chapters → verses)  
- `texts` table for detailed content when needed

## Database Architecture

### Tables Used:
1. **`textindex`** - Main navigation table (FTS3)
   - Contains: `_id`, `book_id`, `ch_no`, `txt_no`, `translit`, `transl2`, `comment`
   - Used for: All navigation, search, previews

2. **`texts`** - Detailed content table
   - Contains: `_id`, `sanskrit`, `translit`, `transl1`, `transl2`, `comment`
   - Used for: Full text content when user opens a specific text

## Navigation Flow

### Level 2 Books (isSimple=1):
```
Books → Verses (from textindex where ch_no='0') → Text Detail (from texts table)
```

### Regular Books:
```
Books → Chapters (distinct ch_no from textindex) → Verses (from textindex) → Text Detail (from texts table)
```

## Key SQL Queries

### 1. Level 2 Book Navigation
```sql
SELECT _id, book_id, song, ch_no, txt_no, translit, transl2, comment 
FROM textindex 
WHERE book_id = '4' AND ch_no = '0' 
ORDER BY CAST(txt_no AS INTEGER) ASC;
```

### 2. Regular Book Chapters
```sql
SELECT DISTINCT _id, book_id, song, ch_no, txt_no, translit, transl2, comment 
FROM textindex 
WHERE book_id = '1' AND ch_no != '0' 
GROUP BY ch_no
ORDER BY CAST(ch_no AS INTEGER) ASC;
```

### 3. Chapter Verses
```sql
SELECT _id, book_id, song, ch_no, txt_no, translit, transl2, comment 
FROM textindex 
WHERE book_id = '1' AND ch_no = '2' 
ORDER BY CAST(txt_no AS INTEGER) ASC;
```

### 4. Full Text Content
```sql
SELECT _id, sanskrit, translit, translit_srch, transl1, transl2, comment 
FROM texts 
WHERE _id = '2052';
```

## Usage Examples

### Level 2 Book Flow
```kotlin
// 1. User selects Level 2 book (bookId = 4)
viewModel.loadBookNavigation(bookId = 4, isLevel2Book = true)

// 2. User clicks on a verse card
fun onVerseCardClick(textIndex: TextIndex) {
    viewModel.selectNavigationItem(textIndex)
    viewModel.loadFullTextContent(textIndex.id) // Load from texts table
}
```

### Regular Book Flow
```kotlin
// 1. User selects regular book (bookId = 1)
viewModel.loadBookNavigation(bookId = 1, isLevel2Book = false)

// 2. User clicks on a chapter
fun onChapterClick(chapterIndex: TextIndex) {
    viewModel.loadChapterTexts(bookId = 1, chapterNo = chapterIndex.chNo!!)
}

// 3. User clicks on a verse
fun onVerseClick(verseIndex: TextIndex) {
    viewModel.selectNavigationItem(verseIndex)
    viewModel.loadFullTextContent(verseIndex.id) // Load from texts table
}
```

### Search Flow
```kotlin
// 1. User searches for "krishna"
viewModel.searchTexts("krishna")
// Uses FTS3: SELECT * FROM textindex WHERE textindex MATCH 'krishna'

// 2. User clicks on search result
fun onSearchResultClick(searchResult: TextIndex) {
    viewModel.selectNavigationItem(searchResult)
    viewModel.loadFullTextContent(searchResult.id) // Load full content
}
```

## Benefits

1. **Unified Navigation** - Single table (textindex) handles all navigation levels
2. **Efficient Queries** - Fast navigation using indexed textindex table
3. **Flexible UI** - Same TextIndex model works for all navigation levels
4. **Search Integration** - Search results are same TextIndex type as navigation
5. **Performance** - Minimal data loading for navigation, full content on-demand

## Implementation Classes

- `TextIndexRepository.kt` - Main repository for textindex operations
- `UnifiedNavigationViewModel.kt` - ViewModel for unified navigation
- `VedabaseRepository.kt` - Coordinator repository with unified methods

## API Methods

### Navigation
- `getBookNavigation(bookId, isLevel2Book)` - Get chapters or verses for a book
- `getChapterTexts(bookId, chapterNo)` - Get verses for a specific chapter
- `getTextNavigation(bookId, txtNo)` - Get specific navigation item

### Content
- `getFullTextContent(textIndexId)` - Get full text from texts table using textindex._id

### Search
- `searchTexts(query)` - Search across all texts using FTS3
