Urban Wildlife Rescue Coordination System - data folder
CM2601 Object Oriented Development | Author: Dulith Athukorala | RGU ID: 2522834
=====================================================================

The application loads these CSV files at start-up and saves them after every change.
The first line of each file is a header row. Rows with invalid values are skipped and
reported with their line number; the valid rows still load.

  teams.csv               rescue team profiles (Feature 2)
                          teamId,name,status,maxIncidents,categories,skills,equipment,members
                          lists are separated by ';'  equipment = TYPE:quantity
                          members = name|phone|role
  incidents.csv           reported incidents with priority, status and assigned team (Features 1, 3, 4)
  incoming_reports.csv    a batch of new reports for "Process incoming reports" (Feature 7a);
                          3 of its 9 rows are invalid on purpose to show the error handling

Created while the program runs:
  activity_log.csv        assignments and status changes (Feature 5d)
  reports/                rescue reports of completed and pending incidents (Feature 5e)
