# SPEC: Add Legend to metrics page

## Goal
Add Legend to metrics page to explain the metrics

## Desired behavior
Show a list of metrics and a description below the chart.

Affected file: src/main/resources/templates/gmetric/index.html


Legend
| Metric | Description | Target Group |
|--------|------|----------| 
| Lost Balls | Count of lost balls per round | High Handicaper |
| Double Bogey+ | Count of double bogeys or higher per round | High Handicaper |
| Bogey+ | Count of bogeys or higher per round | Mid Handicaper |
| Handicap | Official Handicap, thats the number everone want to improve | All |
| Eclectic | Eclectic of your gome course over the last 10 rounds or year | All |
| Consistency | How strong your stroke count fluctuates on your home course, low numbers are better | Mid Handicaper |
| Played Rounds | Played Rounds per month or per year, indicates the intensity of your play | All  |
|----|------| -- |

