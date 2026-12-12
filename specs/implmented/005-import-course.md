# SPEC: Import Course Data from OpenstreetMap/Overpass

## Goal
 - Make 'Played Rounds' a submenu containing following menu items 'Add Round' and 'Import course'
 - Add new menu item 'Add Round' and connect it to page 'Played Rounds' - this page exists
 - Add new menu item 'Import course' and connect it to page 'Import course' - new page

### Page: Import course
Show a list of courses that can be imported. Use GolfCourseOsService.findAll(), filter all imported courses.

### Process: Import of a course
- Create new repository 'GolfCourseRepository' to store 'GolfCourse'
- Use GolfCourseDetailsService.findDetails to get course data and save it to 'GolfCourseRepository'
- In case of an error: show an error message to the user

