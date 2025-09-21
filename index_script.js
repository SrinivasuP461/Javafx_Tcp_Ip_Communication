

let sendPositionInterval;

function onConnectionStatusChanged(isNowConnected, message) {
  console.log("Connection Status Changed:", isNowConnected ? "Connected" : "Disconnected");  // Debug log
  
  isConnected = isNowConnected;

  // Update LED
//   setLED('led-connection', isNowConnected, isNowConnected ? 'green' : 'red');

  let connection_status_element = document.getElementById('connection_status');
  let connection_status_text_element = document.getElementById('connection_status_text');

  // Update button text and color
  const btn = document.getElementById('connectBtn');
  if (isNowConnected) {
    btn.textContent = "Disconnect";
    btn.classList.remove('btn-success');
    btn.classList.add('btn-danger');
    connection_status_element.style.backgroundColor = "green";
    connection_status_text_element.textContent = "Connected";

    // Start calling send_position_fn every 500 milliseconds
    console.log("Starting interval to send position...");  // Debug log
    sendPositionInterval = setInterval(() => {
      console.log("Sending position...");  // Debug log
      sendPosition();  // Call your function
    }, 500);

  } else {
    btn.textContent = "Connect";
    btn.classList.remove('btn-danger');
    btn.classList.add('btn-success');
    connection_status_element.style.backgroundColor = "red";
    connection_status_text_element.textContent = "Not Connected";

    // Stop calling send_position_fn
    console.log("Clearing interval...");  // Debug log
    if (sendPositionInterval) {
      clearInterval(sendPositionInterval);
      sendPositionInterval = null;
    }
  }



// ======================================================================================================
// ======================================================================================================
// =======================================================================================================
// var chart1;

// var monitor_azimuth = 125;


// function createChart1() {
//     var options = {
//         series: [0], // Initial data, will be updated later
//         chart: {
//             height: 220,
//             type: 'radialBar',
//             toolbar: {
//                 show: false
//             }
//         },
//         plotOptions: {
//             radialBar: {
//                 startAngle: 0,
//                 endAngle: 360,
//                 hollow: {
//                     margin: 0,
//                     size: '70%',
//                     background: '#fff',
//                     image: undefined,
//                     imageOffsetX: 0,
//                     imageOffsetY: 0,
//                     position: 'front',
//                     dropShadow: {
//                         enabled: true,
//                         top: 3,
//                         left: 0,
//                         blur: 4,
//                         opacity: 0.24
//                     }
//                 },
//                 track: {
//                     background: '#fff',
//                     strokeWidth: '67%',
//                     margin: 0, // margin is in pixels
//                     dropShadow: {
//                         enabled: false,
//                         top: -3,
//                         left: 0,
//                         blur: 4,
//                         opacity: 0.35
//                     }
//                 },
//                 dataLabels: {
//                     show: true,
//                     name: {
//                         offsetY: -10,
//                         show: true,
//                         color: '#888',
//                         fontSize: '17px'
//                     },
//                     value: {
//                         formatter: function (val) {
//                             var formattedValue = (val * 360 / 100).toFixed(2);
//                             return formattedValue.endsWith('.00') ? formattedValue.split('.')[0] : formattedValue;
//                         },
//                         color: '#111',
//                         fontSize: '36px',
//                         show: true,
//                     }
//                 }
//             }
//         },
//         fill: {
//             type: 'gradient',
//             gradient: {
//                 shade: 'dark',
//                 type: 'horizontal',
//                 shadeIntensity: 0.5,
//                 gradientToColors: ['#ABE5A1'],
//                 inverseColors: true,
//                 opacityFrom: 1,
//                 opacityTo: 1,
//                 stops: [0, 100]
//             }
//         },
//         stroke: {
//             lineCap: 'round'
//         },
//         labels: ['Position'],
//     };

//     chart1 = new ApexCharts(document.querySelector("#chart1"), options);
//     chart1.render();
// }

// function updateChart1() {
//     if (chart1) {
//         var normalizedValue = monitor_azimuth * 100 / 360;
//         chart1.updateSeries([normalizedValue]);
//     }
// }
// document.addEventListener('DOMContentLoaded', function () {
//   createChart1();
//   updateChart1();
// });



      // Show optional connection message
      if (message) {
        const alertBox = document.getElementById('alertBox');
        alertBox.textContent = message;
        alertBox.classList.remove("d-none");
        setTimeout(() => {
          alertBox.classList.add("d-none");
          alertBox.textContent = "";
        }, 4000);
      }
    }


      function updatePacketBuffer(label, hexString) {
  try {
    const hexArray = hexString.trim().split(' ').map(h => parseInt(h, 16));
    if (hexArray.length < 6) return;

    const messageId = hexArray[3];
    const value = hexArray[5];
    const sixthByte = "0x" + value.toString(16).toUpperCase().padStart(2, '0');

    // document.getElementById("sixthByteValue").innerText = sixthByte;
    // document.getElementById("velocityInput").value = value;

    switch (messageId) {
      case 0x45:
        // document.getElementById("velocityValue").innerText = value;
        document.getElementById("velocity_value1").value = value;
        break;
      case 0x21:
        // document.getElementById("homingValue").innerText = value;
        break;
      case 0x44:
        // Make sure bytes 7, 8, 9 exist (i.e., hexArray[6], [7], [8])
        if (hexArray.length >= 9) {
          const intValue = (hexArray[6] << 16) | (hexArray[7] << 8) | hexArray[8];
          const floatValue = intValue / 1000;
          // document.getElementById("queryValue").innerText = floatValue.toFixed(2);
        //   document.getElementById("position_value").value = floatValue.toFixed(2);

        } else {
        //   document.getElementById("queryValue").innerText = value;
        }
        break;
      case 0x25:
        // document.getElementById("stopValue").innerText = value;
        break;
      case 0x27:
        // document.getElementById("bitOpValue").innerText = value;
        break;
    }
  } catch (e) {
    console.error("Error in updatePacketBuffer:", e);
  }
}


    function velocity(value) {
        console.log("velocity() called with:", value);
        document.getElementById("velocity_value").value = value;
    }
// ====================================================================

function sendDynamicVelocity() {
    const input = document.getElementById("velocityInput").value.trim();
    const value = parseInt(input, 10);

    if (isNaN(value) || value < 0 || value > 255) {
        alert("Enter a valid number (0–255).");
        return;
    }

    if (window.javaApp) {
        window.javaApp.sendVelocityDynamicPacket(value);
    } else {
        alert("Java interface not available.");
    }
}

// ======================================================================
     function sendStop() {
        if (window.javaApp) {
            window.javaApp.sendStopPacket();
        } else {
            alert("Java app interface not available.");
        }
    }

      function Homingfn(value) {
        console.log("Homing() called with:", value);
        // document.getElementById("temperature_status_text").textContent = value;
    }

// ============================================================================

// send positon
 function sendPosition() {
        if (window.javaApp) {
            window.javaApp.Send_Position_Packet();
        } else {
            alert("Java app interface not available.");
        }
    }

// ============================================================================
     let isConnected = false;

    function toggleConnection() {
      const ip = document.getElementById('ipInput').value.trim();
      const port = document.getElementById('portInput').value.trim();
      const alertBox = document.getElementById('alertBox');

      alertBox.classList.add("d-none");
      alertBox.textContent = "";

      if (!isValidIP(ip)) {
        showAlert("Invalid IP address format. Example: 192.168.1.100");
        return;
      }

      if (!isValidPort(port)) {
        showAlert("Invalid port number. Use a number between 1 and 65535.");
        return;
      }

      if (!isConnected) {
        javaApp.connectFromHtml(ip, port);
      } else {
        javaApp.disconnectFromHtml();
      }
    }

    function isValidIP(ip) {
      const regex = /^(25[0-5]|2[0-4]\d|1?\d{1,2})(\.(25[0-5]|2[0-4]\d|1?\d{1,2})){3}$/;
      return regex.test(ip);
    }

    function isValidPort(port) {
      const num = Number(port);
      return Number.isInteger(num) && num >= 1 && num <= 65535;
    }

    function showAlert(message) {
      const alertBox = document.getElementById('alertBox');
      alertBox.textContent = message;
      alertBox.classList.remove("d-none");
    }

    function setLED(id, state, color = 'green') {
      const led = document.getElementById(id);
      led.className = 'led';
      if (state) {
        led.classList.add(color);
      } else {
        led.classList.add('red');
      }
    }

    
    var chart1;
var monitor_position = 125;

function createChart1() {
    var options = {
        series: [0], // Initial data, will be updated later
        chart: {
            height: 220,
            type: 'radialBar',
            toolbar: {
                show: false
            }
        },
        plotOptions: {
            radialBar: {
                startAngle: 0,
                endAngle: 360,
                hollow: {
                    margin: 0,
                    size: '70%',
                    background: '#fff',
                    dropShadow: {
                        enabled: true,
                        top: 3,
                        left: 0,
                        blur: 4,
                        opacity: 0.24
                    }
                },
                track: {
                    background: '#fff',
                    strokeWidth: '67%',
                    margin: 0,
                    dropShadow: {
                        enabled: false,
                        top: -3,
                        left: 0,
                        blur: 4,
                        opacity: 0.35
                    }
                },
                dataLabels: {
                    show: true,
                    name: {
                        offsetY: -10,
                        show: true,
                        color: '#888',
                        fontSize: '17px'
                    },
                    value: {
                        formatter: function (val) {
                            var formattedValue = (val * 360 / 100).toFixed(2);
                            return formattedValue.endsWith('.00') ? formattedValue.split('.')[0] : formattedValue;
                        },
                        color: '#111',
                        fontSize: '36px',
                        show: true,
                    }
                }
            }
        },
        fill: {
            type: 'gradient',
            gradient: {
                shade: 'dark',
                type: 'horizontal',
                shadeIntensity: 0.5,
                gradientToColors: ['#ABE5A1'],
                inverseColors: true,
                opacityFrom: 1,
                opacityTo: 1,
                stops: [0, 100]
            }
        },
        stroke: {
            lineCap: 'round'
        },
        labels: ['Position'],
    };

    chart1 = new ApexCharts(document.querySelector("#chart1"), options);
    chart1.render();
}

function updateChart1() {
    if (chart1) {
        var normalizedValue = monitor_position * 100 / 360;
        chart1.updateSeries([normalizedValue]);
    }
}

function Rposition(value) {
    console.log("Rposition() called with:", value);

    let parsedValue = parseFloat(String(value).trim());
    if (isNaN(parsedValue)) {
        console.error("Invalid azimuth value:", value);
        return;
    }

    monitor_position = Math.min(360, Math.max(0, parsedValue));

    document.getElementById("position_value").value = monitor_position.toFixed(2);

    updateChart1();
}


document.addEventListener('DOMContentLoaded', function () {
    createChart1();
    updateChart1();
});




  function sendVelocityPackets_12_24_48(value) {
            if (window.javaApp) {
                window.javaApp.sendVelocityDynamicPacket(value);
            } else {
                alert("Java interface not available.");
            }
        }