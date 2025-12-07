import React from 'react';
import FullCalendar from '@fullcalendar/react';
import dayGridPlugin from '@fullcalendar/daygrid';
import timeGridPlugin from '@fullcalendar/timegrid';
import listPlugin from '@fullcalendar/list';
import interactionPlugin from '@fullcalendar/interaction';
import { getEventsInRange } from '../../api/calendarApi';
import { Box } from '@mui/material';

const EventCalendar = ({ onEventClick }) => {

  const fetchEvents = (fetchInfo, successCallback, failureCallback) => {
    getEventsInRange(fetchInfo.startStr, fetchInfo.endStr)
      .then(eventData => {
        const formattedEvents = eventData.map(event => ({
          id: event.id,
          title: event.title,
          start: event.startTime,
          end: event.endTime,
          extendedProps: {
            ...event
          },
          // Enhanced colors for events
          backgroundColor: event.autoScheduled ? 'rgba(3, 218, 198, 0.7)' : 'rgba(142, 68, 173, 0.7)', // Slightly transparent
          borderColor: event.autoScheduled ? '#03DAC6' : '#8E44AD',
          textColor: '#EAEAEA', // Light text for dark background
          // Add a border or box-shadow for better definition
          classNames: ['custom-event-style'], // Custom class for additional styling below
        }));
        successCallback(formattedEvents);
      })
      .catch(error => {
        console.error("Error fetching calendar events:", error);
        failureCallback(error);
      });
  };

  const handleEventClick = (clickInfo) => {
    onEventClick(clickInfo.event.extendedProps);
  };

  return (
    <Box sx={{
      '.fc': {
        '--fc-border-color': 'rgba(255, 255, 255, 0.12)',
        '--fc-daygrid-day-bg-color': 'transparent',
        '--fc-list-even-row-bg-color': 'rgba(255, 255, 255, 0.05)',
        '--fc-list-odd-row-bg-color': 'rgba(255, 255, 255, 0.08)',
        '--fc-page-bg-color': 'transparent',
        '--fc-theme-standard .fc-list-day-cushion': {
            backgroundColor: 'rgba(255, 255, 255, 0.1)'
        },
         '.fc-scrollgrid, .fc-list': {
             border: 'none',
         },
        '.fc-toolbar-title': {
          color: '#EAEAEA',
        },
        '.fc-button': {
          backgroundColor: 'rgba(255, 255, 255, 0.1)',
          color: '#EAEAEA',
          border: 'none',
          '&:hover': {
            backgroundColor: 'rgba(255, 255, 255, 0.2)',
          }
        },
        '.fc-button-primary:not(:disabled).fc-button-active': {
             backgroundColor: '#8E44AD'
        },
        '.fc-daygrid-day-number, .fc-col-header-cell-cushion': {
          color: '#A9A9A9',
        },
        '.fc-day-today': {
            backgroundColor: 'rgba(142, 68, 173, 0.1)'
        },
        // --- NEW EVENT STYLES ---
        '.fc-event': {
          borderRadius: '4px', // Slightly rounded corners
          padding: '4px 6px',  // More padding for better clickability/readability
          marginBottom: '2px', // Space between events
          fontWeight: '600',   // Bolder text
          fontSize: '0.85rem', // Slightly larger font
          boxShadow: '0 1px 3px rgba(0,0,0,0.2)', // Subtle shadow for depth
          border: '1px solid rgba(255, 255, 255, 0.05)', // Subtle border
          '&:hover': {
            boxShadow: '0 2px 5px rgba(0,0,0,0.3)', // More prominent shadow on hover
            transform: 'translateY(-1px)', // Slight lift effect
            transition: 'all 0.2s ease-in-out',
          }
        },
        '.fc-event-main': {
            whiteSpace: 'normal', // Allow text to wrap if it's too long
        },
        '.fc-event-title': {
            paddingLeft: '5px', // Space between dot and title
        },
        '.fc-event-time': {
            fontWeight: 'normal',
            opacity: 0.8,
        }
        // --- END NEW EVENT STYLES ---
      }
    }}>
      <FullCalendar
        plugins={[dayGridPlugin, timeGridPlugin, listPlugin, interactionPlugin]}
        initialView="dayGridMonth"
        headerToolbar={{
          left: 'prev,next today',
          center: 'title',
          right: 'dayGridMonth,timeGridWeek,listWeek'
        }}
        events={fetchEvents}
        editable={true}
        selectable={true}
        eventClick={handleEventClick}
        height="auto"
      />
    </Box>
  );
};

export default EventCalendar;